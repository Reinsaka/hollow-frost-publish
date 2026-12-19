package dev.hollowfrost.light.mixin;

import dev.hollowfrost.light.BeamField;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(net.minecraft.world.level.chunk.LevelChunk.class)
abstract class ChunkMixin {
    @Shadow public abstract Level getLevel();
    @Inject(method="setBlockState",at=@At("RETURN"))
    private void hollowfrost$changed(BlockPos p,BlockState next,boolean moving,CallbackInfoReturnable<BlockState> cir){
        BlockState old=cir.getReturnValue();
        if(old!=null&&BeamField.opaque(old)!=BeamField.opaque(next))BeamField.of(getLevel()).changed(p);
    }
}
