package dev.hollowfrost.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.hollowfrost.world.gen.Cable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import org.joml.Matrix4f;
import java.util.*;

@EventBusSubscriber(modid="hollowfrost",value=Dist.CLIENT)
public final class CableRenderer {
    private static final Map<ChunkPos,Map<Cable,AABB>> byChunk=new HashMap<>();
    private static final ResourceLocation BLACK=ResourceLocation.withDefaultNamespace("textures/block/black_concrete.png");
    public static void accept(Cable span){
        byChunk.computeIfAbsent(new ChunkPos(span.a()),k->new HashMap<>()).put(span,
            AABB.encapsulatingFullBlocks(span.a(),span.b()).inflate(0,span.sag()*.1,0));
    }
    @SubscribeEvent public static void remove(ChunkEvent.Unload e){
        if(e.getLevel().isClientSide())byChunk.remove(e.getChunk().getPos());
    }
    @SubscribeEvent public static void clear(LevelEvent.Unload e){
        if(e.getLevel().isClientSide())byChunk.clear();
    }
    @SubscribeEvent public static void render(RenderLevelStageEvent e){
        if(e.getStage()!=RenderLevelStageEvent.Stage.AFTER_ENTITIES || byChunk.isEmpty())return;
        var mc=Minecraft.getInstance();
        var level=mc.level;
        if(level==null||level.dimension()!=Level.OVERWORLD)return;
        var buffers=mc.renderBuffers().bufferSource();
        var type=RenderType.entityCutoutNoCull(BLACK);
        var stack=e.getPoseStack();
        var camera=e.getCamera().getPosition();
        VertexConsumer v=null;
        for(var spans:byChunk.values())for(var entry:spans.entrySet()){
            if(!e.getFrustum().isVisible(entry.getValue()))continue;
            var cable=entry.getKey();
            var a=cable.a();var b=cable.b();
            if(!level.hasChunkAt(a)||!level.hasChunkAt(b)||
                !level.getBlockState(a).is(Blocks.POLISHED_BLACKSTONE_WALL)||
                !level.getBlockState(b).is(Blocks.POLISHED_BLACKSTONE_WALL))continue;
            if(v==null)v=buffers.getBuffer(type);
            stack.pushPose();
            stack.translate(a.getX()+.5-camera.x,a.getY()+.5-camera.y,a.getZ()+.5-camera.z);
            var m=stack.last().pose();
            float x=b.getX()-a.getX(), y=b.getY()-a.getY(), z=b.getZ()-a.getZ();
            float half=.058f,scale=half/(float)Math.max(1,Math.hypot(x,z));
            float px=0,py=0,pz=0;
            for(int i=1;i<=16;i++){
                float t=i/16f,nx=t*x,ny=t*y-.4f*cable.sag()*t*(1-t),nz=t*z;
                ribbon(v,m,px,py,pz,nx,ny,nz,0,half,0);
                ribbon(v,m,px,py,pz,nx,ny,nz,-z*scale,0,x*scale);
                px=nx;py=ny;pz=nz;
            }
            stack.popPose();
        }
        if(v!=null)buffers.endBatch(type);
    }
    private static void ribbon(VertexConsumer v,Matrix4f m,float a,float b,float c,float x,float y,float z,
                               float i,float j,float k){
        vertex(v,m,a-i,b-j,c-k);vertex(v,m,a+i,b+j,c+k);
        vertex(v,m,x+i,y+j,z+k);vertex(v,m,x-i,y-j,z-k);
    }
    private static void vertex(VertexConsumer v,Matrix4f m,float x,float y,float z){
        v.addVertex(m,x,y,z).setColor(255,255,255,255).setUv(.5f,.5f)
            .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0,1,0);
    }
}
