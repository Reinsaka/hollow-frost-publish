package dev.hollowfrost.client;

import dev.hollowfrost.HollowConfig;
import dev.hollowfrost.HollowFrost;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import java.nio.file.*;
import java.util.Properties;

/** Only touches mesh lighting. Never writes to a light engine, block, save or shader pack. */
@EventBusSubscriber(modid="hollowfrost",value=Dist.CLIENT)
public final class LayerLight {
    private static final int TILT,FILL;
    private record Rays(float degrees,int[] rise,int[] run){
        Rays(float degrees){
            this(degrees,new int[16],new int[16]);
            double tilt=Math.toRadians(degrees);
            for(int i=0;i<16;i++){
                rise[i]=(int)Math.round(Math.cos(tilt)*(i+1));
                run[i]=-(int)Math.round(Math.sin(tilt)*(i+1));
            }
        }
    }
    private static volatile Rays rays;
    private static final ThreadLocal<BlockPos.MutableBlockPos> POS=ThreadLocal.withInitial(BlockPos.MutableBlockPos::new);
    private record Scene(ClientLevel level,int base,int gap){}
    private static volatile Scene scene;
    private static volatile boolean shader;
    private static java.lang.reflect.Method shaderMethod,rotation;
    private static Object iris;
    public static volatile boolean sawMesh,sawSlice,sawSky;
    static {
        var p=new Properties();
        var path=FMLPaths.CONFIGDIR.get().resolve("hollowfrost-light.properties");
        if(Files.exists(path))try(var stream=Files.newInputStream(path)){p.load(stream);}
        catch(Exception ex){System.err.println("Hollow Frost lighting config: "+ex);}
        TILT=option(p,"sunTilt",40,-70,70);
        FILL=option(p,"skyFill",12,0,15);
        rays=new Rays(TILT);
        try{
            Class<?> api=Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            iris=api.getMethod("getInstance").invoke(null);
            shaderMethod=api.getMethod("isShaderPackInUse");
            rotation=api.getMethod("getSunPathRotation");
        }catch(ReflectiveOperationException | LinkageError ignored){}
    }
    private static int option(Properties p,String key,int fallback,int min,int max){
        try{return Math.clamp(Integer.parseInt(p.getProperty(key).trim()),min,max);}
        catch(RuntimeException e){return fallback;}
    }
    @SubscribeEvent
    public static void update(ClientTickEvent.Post event){
        var mc=Minecraft.getInstance();
        var level=mc.level;
        if(level==null || level.dimension()!=Level.OVERWORLD){scene=null;return;}
        if(shaderMethod!=null)try{
            shader=(boolean)shaderMethod.invoke(iris);
            float angle=shader && rotation!=null?(float)rotation.invoke(iris):TILT;
            if(Float.isFinite(angle) && rays.degrees!=angle)rays=new Rays(angle);
        }
        catch(ReflectiveOperationException e){shaderMethod=null;shader=true;}
        if(scene!=null && scene.level==level)return;
        scene=null;
        var server=mc.getSingleplayerServer();
        HollowConfig cfg=HollowConfig.DEFAULT;
        if(server!=null){
            var gen=HollowFrost.generator(server.overworld());
            if(gen==null)return;
            cfg=gen.cfg;
        }else{
            if(mc.player==null || !level.hasChunkAt(mc.player.blockPosition()) ||
                !level.getBiome(mc.player.blockPosition()).unwrapKey().map(k->k.location().getNamespace().equals("hollowfrost")).orElse(false))return;
        }
        scene=new Scene(level,cfg.base(),cfg.gap());
        mc.levelRenderer.allChanged();
    }
    public static float rayAngle(){return rays.degrees;}
    public static int angle(){return scene==null||shader?0:TILT;}
    public static boolean shaderActive(){return shader;}
    private static LevelChunk chunk(ClientLevel level,int x,int z){
        return level.getChunkSource().getChunk(x>>4,z>>4,ChunkStatus.FULL,false);
    }
    // The local Z tilt is applied after the vanilla -90 degree yaw. At noon the ray
    // therefore runs towards negative world Z. Bake a short, occlusion-aware sky term
    // into the mesh. Day, night and weather remain part of the ordinary light map.
    public static int sample(BlockPos pos,int sky,boolean slice){
        Scene s=scene;
        if(s==null || sky>=FILL)return sky;
        int x=pos.getX(),z=pos.getZ(),y=pos.getY();
        if(y<s.base-10 || y>=s.base+2*s.gap-30)return sky;
        int deck=s.base+(y<s.base+s.gap-30?s.gap:2*s.gap);
        if(y>deck-30)return sky;
        LevelChunk column=chunk(s.level,x,z);
        if(column==null)return sky;
        var p=POS.get();
        if(!column.getBlockState(p.set(x,deck-8,z)).canOcclude())return sky;
        Rays path=rays;
        int clear=0;
        LevelChunk ray=column;
        int last=z>>4;
        for(int i=0;i<16;i++){
            int v=z+path.run[i];
            if((v>>4)!=last){
                ray=chunk(s.level,x,v);last=v>>4;
                if(ray==null)break;
            }
            if(ray.getBlockState(p.set(x,y+path.rise[i],v)).canOcclude())break;
            clear++;
        }
        if(clear<2)return sky;
        if(slice){if(!sawSlice)sawSlice=true;}else if(!sawMesh)sawMesh=true;
        return Math.max(sky,Math.min(FILL,(clear+2)*FILL/16));
    }
}
