package dev.hollowfrost.world.gen;

import dev.hollowfrost.world.layout.WorldLayout;
import dev.hollowfrost.world.layout.WorldLayout.Outpost;
import dev.hollowfrost.HollowFrost;
import net.minecraft.core.BlockPos;
import net.neoforged.neoforge.event.level.ChunkWatchEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import static dev.hollowfrost.world.gen.Palette.*;
import static dev.hollowfrost.world.gen.IndustrialCity.*;
import static dev.hollowfrost.world.layout.WorldLayout.pick;

/** Passive wire remnants. There are no connectors, ticking entities or power grids. */
public final class LineRuins {
    private final ChunkContext c;
    private final WorldLayout map;
    private final int ax,az,snapped;
    private final Outpost p;
    private final int l;
    private final double dx,dz;
    private final boolean suspension;
    private final BlockState arm;
    private static final BlockState PORCELAIN=Blocks.DIORITE_WALL.defaultBlockState();
    private static final BlockState BAND=Blocks.POLISHED_BLACKSTONE_WALL.defaultBlockState();
    private static final BlockState SHADE=Blocks.BLACKSTONE_SLAB.defaultBlockState();
    private static final BlockState BULB=Blocks.SHROOMLIGHT.defaultBlockState();
    private static final BlockState DARK=Blocks.BLACK_CONCRETE.defaultBlockState();
    private static final int[] OFFSETS={-4,0,4};

    LineRuins(ChunkContext c,Outpost p,int layer,double dx,double dz){
        this(c,c.layout(),p,layer,dx,dz);
    }
    private LineRuins(ChunkContext c,WorldLayout map,Outpost p,int layer,double dx,double dz){
        this.c=c;this.map=map;this.p=p;l=layer;this.dx=dx;this.dz=dz;
        suspension=(p.seed()&1024)==0;
        boolean ew=Math.abs(dx)>=Math.abs(dz);
        ax=ew?0:dz>0?-1:1; az=ew?(dx>0?1:-1):0;
        snapped=p.fallen()?32*(pick(p.seed()>>>22,3)-1):1000;
        arm=CHAIN.setValue(RotatedPillarBlock.AXIS,ew?Direction.Axis.Z:Direction.Axis.X);
    }
    private int x(int u,int v){return p.x()+(int)Math.round(u*dx-(v+10)*dz);}
    private int z(int u,int v){return p.z()+(int)Math.round(u*dz+(v+10)*dx);}
    private int ground(int u,int v){
        int x=x(u,v),z=z(u,v);
        return l==0?map.sample(x,z).groundY():map.settings().y(l)+map.relief(x,z,l,map.local(x,z));
    }
    private void put(int u,int h,int v,BlockState s){c.writer().set(x(u,v),h,z(u,v),s);}
    private void cross(int u,int h,int q,BlockState s){
        c.writer().set(x(u,0)+ax*q,h,z(u,0)+az*q,s);
    }
    private int cachedU=Integer.MIN_VALUE,cachedHeight;
    private int top(int u){
        if(cachedU!=u){
            cachedHeight=Math.max(p.y()+15,ground(u,0)+12);
            cachedU=u;
        }
        return cachedHeight;
    }
    private BlockPos clip(int u,int v){
        if(u==snapped){
            int a=u+4+v,b=-15+v/3;
            return new BlockPos(x(a,b),ground(a,b)+3,z(a,b));
        }
        int q=suspension && v==0?-3:v;
        return new BlockPos(x(u,0)+ax*q,top(u)+(suspension?(v==0?3:-2):2),z(u,0)+az*q);
    }
    // Only the chunk owning the first clamp advertises a span. No neighbour reads.
    public static void onSent(ChunkWatchEvent.Sent event){
        var g=HollowFrost.generator(event.getLevel());
        if(g==null)return;
        var pos=event.getPos();
        var map=g.map();
        for(int l=0;l<3;l++){
            var p=map.outpost(pos.x>>4,pos.z>>4,l,true);
            if(p==null)continue;
            double angle=(p.seed()&511)*.01227;
            var line=new LineRuins(null,map,p,l,Math.cos(angle),Math.sin(angle));
            for(int u=-64;u<64;u+=32){
                if(Math.abs(line.x(u,0)-pos.getMiddleBlockX())>28 ||
                   Math.abs(line.z(u,0)-pos.getMiddleBlockZ())>28)continue;
                for(int v:OFFSETS){
                    var a=line.clip(u,v);
                    if(!pos.equals(new net.minecraft.world.level.ChunkPos(a)) ||
                       !event.getChunk().getBlockState(a).is(BAND.getBlock()))continue;
                    var b=line.clip(u+32,v);
                    PacketDistributor.sendToPlayer(event.getPlayer(),new Cable(a,b,
                        u==line.snapped||u+32==line.snapped?13:22+v));
                }
            }
        }
    }
    void paint(){
        for(int u=-64;u<=64;u+=32){
            int r=u==snapped?24:8;
            if(!c.writer().intersects(x(u,0)-r,z(u,0)-r,x(u,0)+r,z(u,0)+r))continue;
            if(u==snapped)fallen(u);else standing(u);
            for(int v:OFFSETS){
                var at=clip(u,v);
                c.writer().set(at.getX(),at.getY(),at.getZ(),BAND);
            }
        }
    }
    private void standing(int u){
        int base=ground(u,0),h=top(u);
        var shaft=suspension?CONCRETE_LIGHT:DARK;
        for(int y=base-1;y<=h+(suspension?6:1);y++)
            put(u,y,0,y<=base+1?CONCRETE_GRAY:y==h-5||y==h-1?RUST:shaft);
        for(int v=-4;v<=4;v++){
            cross(u,h,v,v==0?IRON:RUST);
            if(suspension && v<=0)cross(u,h+5,v,IRON);
            if(Math.abs(v)==1)cross(u,h-1,v,IRON);
        }
        for(int v:OFFSETS){
            int k=clip(u,v).getY(),q=suspension&&v==0?-3:v;
            cross(u,suspension?k+1:k-1,q,PORCELAIN);
        }
        if(!suspension || u==0){
            for(int v=1;v<=7;v++){
                int y=h-6+v/4;
                if(v==4)cross(u,y-1,-v,IRON);
                cross(u,y,-v,v==4||v==1?IRON:arm);
            }
            cross(u,h-5,-7,SHADE);
            cross(u,h-6,-7,(u==0||u==64)?BULB:DARK);
            cross(u,h-6,-8,SHADE);
        }
    }
    private void fallen(int u){
        int base=ground(u,0);
        for(int j=-1;j<=3;j++)put(u,base+j,0,j==3?RUST:CONCRETE_GRAY);
        for(int j=1;j<=16;j++){
            int k=u+j/4;
            int y=ground(k,-j)+Math.max(1,4-j/3);
            put(k,y,-j,j%7==0?RUST:suspension?CONCRETE_LIGHT:DARK);
            if(j>=5&&j<=12&&j%2==0)put(k,y+1,-j,SNOW_BLOCK);
        }
        for(int v=-4;v<=4;v++){
            int a=u+4+v,b=-15+v/3,h=ground(a,b);
            put(a,h+1,b,RUST);
            if(v%4==0)put(a,h+2,b,PORCELAIN);
            if(v>0)put(a+2,h+1,b-1,arm);
        }

    }
}
