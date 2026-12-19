package dev.hollowfrost.light.mixin;

import dev.hollowfrost.light.BeamField;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(net.minecraft.world.level.lighting.LightEngine.class)
abstract class LightMixin {
    @Shadow @Final protected net.minecraft.world.level.chunk.LightChunkGetter chunkSource;
    @Inject(method="getLightValue",at=@At("RETURN"),cancellable=true)
    private void hollowfrost$lamp(BlockPos p,CallbackInfoReturnable<Integer> cir){
        if((Object)this instanceof net.minecraft.world.level.lighting.BlockLightEngine &&
           chunkSource.getLevel() instanceof Level level){
            int n=BeamField.of(level).sample(p);
            if(n>cir.getReturnValueI())cir.setReturnValue(n);
        }
    }
}
