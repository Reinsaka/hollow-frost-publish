package dev.hollowfrost.client.mixin;

import dev.hollowfrost.client.LayerLight;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LevelRenderer.class)
abstract class SkyMixin {
    @ModifyArg(method="renderSky",slice=@Slice(from=@At(value="FIELD",target="Lcom/mojang/math/Axis;YP:Lcom/mojang/math/Axis;")),
        at=@At(value="INVOKE",target="Lcom/mojang/blaze3d/vertex/PoseStack;mulPose(Lorg/joml/Quaternionf;)V",ordinal=1),index=0)
    private Quaternionf hollowfrost$tilt(Quaternionf original){
        int degrees=LayerLight.angle();
        if(degrees==0)return original;
        LayerLight.sawSky=true;
        return new Quaternionf().rotationZ((float)Math.toRadians(degrees)).mul(original);
    }

    @Inject(method="getLightColor(Lnet/minecraft/world/level/BlockAndTintGetter;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;)I",
        at=@At("RETURN"),cancellable=true)
    private static void hollowfrost$fill(BlockAndTintGetter view,BlockState state,BlockPos pos,CallbackInfoReturnable<Integer> result){
        int old=result.getReturnValueI();
        int sky=(old>>20)&15;
        int lit=LayerLight.sample(pos,sky,false);
        if(lit!=sky)result.setReturnValue((old&~(15<<20))|(lit<<20));
    }
}
