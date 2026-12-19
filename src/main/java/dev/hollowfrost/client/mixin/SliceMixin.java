package dev.hollowfrost.client.mixin;

import dev.hollowfrost.client.LayerLight;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LightLayer;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets="net.caffeinemc.mods.sodium.client.world.LevelSlice",remap=false)
abstract class SliceMixin {
    @Shadow @Final private net.minecraft.client.multiplayer.ClientLevel level;
    @Inject(method="getBrightness",at=@At("RETURN"),cancellable=true,require=0,remap=false)
    private void hollowfrost$fill(LightLayer layer,BlockPos pos,CallbackInfoReturnable<Integer> result){
        if(layer==LightLayer.BLOCK){
            int lamp=dev.hollowfrost.light.BeamField.of(level).sample(pos);
            if(lamp>result.getReturnValueI())result.setReturnValue(lamp);
            return;
        }
        int old=result.getReturnValueI();
        int lit=LayerLight.sample(pos,old,true);
        if(lit!=old)result.setReturnValue(lit);
    }
}
