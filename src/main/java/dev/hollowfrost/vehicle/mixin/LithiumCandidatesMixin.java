package dev.hollowfrost.vehicle.mixin;

import dev.hollowfrost.vehicle.HalfTrackBounds;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.EntityGetter;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Lithium's noCollision shortcut checks only whether its iterator has an element. */
@Pseudo
@Mixin(targets = "net.caffeinemc.mods.lithium.common.world.WorldHelper", remap = false)
abstract class LithiumCandidatesMixin {
    @Inject(method = "getEntitiesForCollision", at = @At("RETURN"), cancellable = true, require = 0)
    private static void hollowfrost$filterVehicle(EntityGetter level, AABB query, Entity mover,
                                                 CallbackInfoReturnable<List<Entity>> result) {
        List<Entity> entities = result.getReturnValue();
        ArrayList<Entity> filtered = null;
        for (int i = entities.size() - 1; i >= 0; --i) {
            if (entities.get(i).getBoundingBox() instanceof HalfTrackBounds body && !body.intersectsBody(query)) {
                if (filtered == null) filtered = new ArrayList<>(entities);
                filtered.remove(i);
            }
        }
        if (filtered != null) result.setReturnValue(filtered);
    }
}
