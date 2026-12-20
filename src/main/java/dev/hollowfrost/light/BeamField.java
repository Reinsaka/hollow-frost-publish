package dev.hollowfrost.light;

import dev.hollowfrost.light.Searchlight.Head;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import net.minecraft.world.phys.Vec3;
import it.unimi.dsi.fastutil.longs.*;
import net.minecraft.core.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import java.util.*;
import java.util.function.BiConsumer;

/** Per-level immutable snapshots. Only the level thread ever traverses blocks.
 * This overlay is sampled after vanilla propagation, so its edge cannot spread. */
public final class BeamField {
    public static final int RANGE=32;
    private static final double HALF_ANGLE=Math.toRadians(22.5);
    private static final double COS2=Math.pow(Math.cos(HALF_ANGLE),2);
    private static final double SPREAD2=Math.pow(Math.tan(HALF_ANGLE),2);
    public interface Owner { BeamField hollowfrost$field(); }
    public static BeamField of(Level level){return ((Owner)level).hollowfrost$field();}
    public static BiConsumer<Level,Long> redraw=(l,k)->{};
    public static void register(){
        var game=NeoForge.EVENT_BUS;
        game.addListener(BeamField::tick);
        game.addListener(BeamField::load);
        game.addListener(BeamField::unload);
    }
    private static void tick(LevelTickEvent.Post event){
        Level l=event.getLevel();of(l).flush(l);
    }
    private static void load(ChunkEvent.Load e){
        if(e.getLevel() instanceof Level l && e.getChunk() instanceof LevelChunk c)
            of(l).chunk(c.getPos(),false);
    }
    private static void unload(ChunkEvent.Unload e){
        if(e.getLevel() instanceof Level l && e.getChunk() instanceof LevelChunk c)
            of(l).chunk(c.getPos(),true);
    }
    // Keep the storage position as the identity, never as the world light source.
    private record Pose(Vec3 origin,Vec3 axis) {
        static Pose of(Head lamp,SubLevelContainer fleet){
            BlockPos key=lamp.getBlockPos();
            double yaw=Math.toRadians(lamp.yaw()),pitch=Math.toRadians(lamp.pitch());
            Vec3 direction=new Vec3(-Math.sin(yaw)*Math.cos(pitch),Math.sin(pitch),Math.cos(yaw)*Math.cos(pitch));
            Vec3 center=Vec3.atCenterOf(key);
            if(fleet==null||!fleet.inBounds(key))return new Pose(center,direction);
            var plot=fleet.getPlot(key.getX()>>4,key.getZ()>>4);
            if(plot==null||plot.getSubLevel().isRemoved())return null;
            var transform=plot.getSubLevel().logicalPose();
            Vec3 world=transform.transformPosition(center);
            return new Pose(world,transform.transformPosition(center.add(direction)).subtract(world).normalize());
        }
        boolean near(Pose old){
            return old!=null&&origin.distanceToSqr(old.origin)<.04&&axis.dot(old.axis)>.99985;
        }
    }
    // Static lamps use block positions, mobile lamps use persistent vehicle IDs.
    private final Map<UUID,Pose> vehicles=new HashMap<>();
    private final Map<Object,Pose> poses=new HashMap<>();
    private final Map<BlockPos,Head> lamps=new HashMap<>();
    private final Map<Object,Long2ObjectOpenHashMap<byte[]>> beams=new HashMap<>();
    private final Set<Object> pending=new HashSet<>();
    private volatile Long2ObjectOpenHashMap<byte[]> light=new Long2ObjectOpenHashMap<>();
    private volatile boolean active;
    private static int index(int x,int y,int z){return (y&15)<<8|(z&15)<<4|(x&15);}
    public int sample(BlockPos pos){
        var snapshot=light;
        if(snapshot.isEmpty())return 0;
        byte[] data=snapshot.get(SectionPos.asLong(pos));
        return data==null?0:data[index(pos.getX(),pos.getY(),pos.getZ())];
    }
    public synchronized void refresh(Head lamp){
        var p=lamp.getBlockPos();
        lamps.put(p,lamp);pending.add(p);active=true;
    }
    public synchronized void remove(Head lamp){
        if(lamps.remove(lamp.getBlockPos(),lamp))pending.add(lamp.getBlockPos());
        active=!lamps.isEmpty() || !vehicles.isEmpty();
    }
    public synchronized void headlight(UUID id,Vec3 source,Vec3 aim){
        Pose pose = new Pose(source,aim.normalize());
        if(pose.near(vehicles.get(id)))return;
        vehicles.put(id,pose);
        pending.add(id);
        active=true;
    }
    public synchronized void removeHeadlight(UUID id){
        if(vehicles.remove(id)!=null)pending.add(id);
        active=!lamps.isEmpty() || !vehicles.isEmpty();
    }
    private synchronized void chunk(ChunkPos c,boolean unload){
        if(!active)return;
        vehicles.forEach((id,pose)->{
            var pos=BlockPos.containing(pose.origin);
            if(Math.abs((pos.getX()>>4)-c.x)<=2 && Math.abs((pos.getZ()>>4)-c.z)<=2)pending.add(id);
        });
        var it=lamps.keySet().iterator();
        while(it.hasNext()){
            BlockPos p=it.next();
            int dx=(p.getX()>>4)-c.x,dz=(p.getZ()>>4)-c.z;
            var pose=poses.get(p);
            if(pose!=null){
                var pos=BlockPos.containing(pose.origin);
                if(Math.abs((pos.getX()>>4)-c.x)<=2&&Math.abs((pos.getZ()>>4)-c.z)<=2)pending.add(p);
            }
            if(unload&&dx==0&&dz==0)it.remove();
        }
        active=!lamps.isEmpty() || !vehicles.isEmpty();
    }
    public static boolean opaque(net.minecraft.world.level.block.state.BlockState state){
        // A thin snow layer is shaded from its own cell, not the cell above.
        return state.canOcclude()&&(!state.is(net.minecraft.world.level.block.Blocks.SNOW)
            ||state.getValue(net.minecraft.world.level.block.SnowLayerBlock.LAYERS)==8);
    }
    public void changed(BlockPos pos){
        if(!active)return;
        synchronized(this){
            var center=Vec3.atCenterOf(pos);
            for(var e:poses.entrySet())if(e.getValue().origin.distanceToSqr(center)<=(RANGE+1)*(RANGE+1))pending.add(e.getKey());
        }
    }
    private synchronized void flush(Level l){
        if(!active&&pending.isEmpty())return;
        var fleet=SubLevelContainer.getContainer(l);
        if(fleet!=null)for(var e:lamps.entrySet()){
            var key=e.getKey();
            if(!fleet.inBounds(key)||!e.getValue().on()||pending.contains(key))continue;
            Pose next=Pose.of(e.getValue(),fleet);
            if(next==null?poses.containsKey(key):!next.near(poses.get(key)))pending.add(key);
        }
        if(pending.isEmpty())return;
        LongSet changed=new LongOpenHashSet();
        for(Object p:pending){
            var previous=beams.remove(p);
            if(previous!=null)changed.addAll(previous.keySet());
            poses.remove(p);
            Head lamp=lamps.get(p);
            Pose pose=vehicles.get(p);
            if(lamp!=null&&!lamp.isRemoved()&&lamp.on())pose=Pose.of(lamp,fleet);
            if(pose!=null){
                poses.put(p,pose);
                var next=cast(l,pose);
                beams.put(p,next);changed.addAll(next.keySet());
            }
        }
        pending.clear();
        if(changed.isEmpty())return;
        var snapshot=light.clone();
        var iter=changed.iterator();
        while(iter.hasNext()){
            long k=iter.nextLong();
            byte[] result=null;
            for(var beam:beams.values()){
                var v=beam.get(k);if(v==null)continue;
                if(result==null)result=v.clone();
                else for(int i=0;i<4096;i++)if(v[i]>result[i])result[i]=v[i];
            }
            if(Arrays.equals(light.get(k),result)){iter.remove();continue;}
            if(result==null)snapshot.remove(k);else snapshot.put(k,result);
        }
        light=snapshot;
        if(l.isClientSide)for(long k:changed)redraw.accept(l,k);
    }

    private static double brightness(double r2){return Math.min(15.,540./r2);}
    public static int intensity(double squaredDistance){
        return squaredDistance<=0||squaredDistance>RANGE*RANGE?0:
            (int)Math.round(brightness(squaredDistance));
    }
    // Use squared radius for a broad, bright center. Apply smoothstep before
    // rounding the shader input to block light for vanilla and Sodium.
    private static int shadedIntensity(double r2,double forward){
        double forward2=forward*forward;
        double radial2=Math.max(0.,r2-forward2);
        double t=Math.max(0.,1.-radial2/(forward2*SPREAD2));
        double weight=t*t*(3-2*t);
        return (int)Math.round(brightness(r2)*weight);
    }
    private static Long2ObjectOpenHashMap<byte[]> cast(Level l,Pose pose){
        var result=new Long2ObjectOpenHashMap<byte[]>();
        var src=BlockPos.containing(pose.origin);
        var axis=pose.axis;
        var visibility=new Visibility(l,src);
        double ox=src.getX()+.5-pose.origin.x,oy=src.getY()+.5-pose.origin.y,oz=src.getZ()+.5-pose.origin.z;
        for(int y=-RANGE;y<=RANGE;y++)for(int z=-RANGE;z<=RANGE;z++)for(int x=-RANGE;x<=RANGE;x++){
            double dx=x+ox,dy=y+oy,dz=z+oz;
            double r=dx*dx+dy*dy+dz*dz;
            if(r>RANGE*RANGE||r<.000001)continue;
            double forward=axis.x*dx+axis.y*dy+axis.z*dz;
            if(forward<=0||forward*forward+1e-9<COS2*r)continue;
            int value=l.isClientSide?shadedIntensity(r,forward):intensity(r);
            if(value==0||!visibility.clear(x,y,z,ox,oy,oz))continue;
            int wx=src.getX()+x,wy=src.getY()+y,wz=src.getZ()+z;
            long key=SectionPos.asLong(wx>>4,wy>>4,wz>>4);
            var section=result.get(key);
            if(section==null)result.put(key,section=new byte[4096]);
            section[index(wx,wy,wz)]=(byte)value;
        }
        return result;
    }

    /** Lamp-to-cell voxel traversal, testing every crossed cell. Unloaded
     * chunks are opaque. No chunk tickets, fluid replacement or helper blocks. */
    private static final class Visibility {
        final LevelChunk[] chunks=new LevelChunk[25];
        final BlockPos.MutableBlockPos at=new BlockPos.MutableBlockPos();
        final int x,y,z,cx,cz;
        Visibility(Level level,BlockPos p){
            x=p.getX();y=p.getY();z=p.getZ();cx=x>>4;cz=z>>4;
            for(int a=-2;a<=2;a++)for(int b=-2;b<=2;b++)
                chunks[12+a+5*b]=level.getChunkSource().getChunkNow(cx+a,cz+b);
        }
        boolean clear(int dx,int dy,int dz,double ox,double oy,double oz){
            int sx=Integer.signum(dx),sy=Integer.signum(dy),sz=Integer.signum(dz);
            double tx=dx==0?Double.POSITIVE_INFINITY:1.0/Math.abs(dx+ox);
            double ty=dy==0?Double.POSITIVE_INFINITY:1.0/Math.abs(dy+oy);
            double tz=dz==0?Double.POSITIVE_INFINITY:1.0/Math.abs(dz+oz);
            double a=tx*(.5+sx*ox),b=ty*(.5+sy*oy),c=tz*(.5+sz*oz);
            int i=0,j=0,k=0;
            while(i!=dx||j!=dy||k!=dz){
                double t=Math.min(a,Math.min(b,c))+1e-10;
                if(a<=t){i+=sx;a+=tx;}
                if(b<=t){j+=sy;b+=ty;}
                if(c<=t){k+=sz;c+=tz;}
                int u=x+i,v=y+j,w=z+k;
                var chunk=chunks[12+((u>>4)-cx)+5*((w>>4)-cz)];
                if(chunk==null||chunk.isOutsideBuildHeight(v)||opaque(chunk.getBlockState(at.set(u,v,w))))return false;
            }
            return true;
        }
    }
}
