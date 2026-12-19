package dev.hollowfrost.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.hollowfrost.light.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.blockentity.*;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.SectionPos;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;

@EventBusSubscriber(modid="hollowfrost",value=Dist.CLIENT)
public final class SearchlightRenderer implements BlockEntityRenderer<Searchlight.Head> {
    private static ModelResourceLocation model(String part){
        return ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath("hollowfrost","block/searchlight_"+part));
    }
    private static final ModelResourceLocation FORK=model("fork"),DRUM=model("drum"),LENS=model("lens");
    @SubscribeEvent public static void models(ModelEvent.RegisterAdditional event){
        event.register(FORK);event.register(DRUM);event.register(LENS);
    }
    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers event){
        event.registerBlockEntityRenderer(Searchlight.TYPE.get(),ctx->new SearchlightRenderer());
        BeamField.redraw=(level,key)->{
            var mc=Minecraft.getInstance();
            if(mc.level==level)mc.levelRenderer.setSectionDirtyWithNeighbors(SectionPos.x(key),SectionPos.y(key),SectionPos.z(key));
        };
    }
    @Override public void render(Searchlight.Head head,float partial,PoseStack stack,MultiBufferSource buf,int light,int overlay){
        stack.pushPose();
        stack.translate(.5,9./16,.5);
        stack.mulPose(Axis.YP.rotationDegrees(-head.yaw()));
        draw(head,FORK,stack,buf,light,overlay);
        stack.mulPose(Axis.XP.rotationDegrees(-head.pitch()));
        draw(head,DRUM,stack,buf,light,overlay);
        if(head.on())draw(head,LENS,stack,buf,LightTexture.FULL_BRIGHT,overlay);
        stack.popPose();
    }
    private static void draw(Searchlight.Head head,ModelResourceLocation part,PoseStack poses,MultiBufferSource buf,int light,int overlay){
        var mc=Minecraft.getInstance();
        poses.pushPose();
        poses.translate(-.5,-9./16,-.5);
        mc.getBlockRenderer().getModelRenderer().renderModel(poses.last(),
            buf.getBuffer(RenderType.entitySolid(TextureAtlas.LOCATION_BLOCKS)),head.getBlockState(),
            mc.getModelManager().getModel(part),1,1,1,light,overlay);
        poses.popPose();
    }
}
