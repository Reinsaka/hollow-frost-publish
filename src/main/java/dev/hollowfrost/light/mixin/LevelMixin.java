package dev.hollowfrost.light.mixin;

import dev.hollowfrost.light.BeamField;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Level.class)
abstract class LevelMixin implements BeamField.Owner {
    @Unique private final BeamField hollowfrost$lights=new BeamField();
    public BeamField hollowfrost$field(){return hollowfrost$lights;}
}
