package dev.hollowfrost.vehicle.mixin;

import dev.hollowfrost.vehicle.HalfTrackBounds;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.EntityGetter;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.callback.LocalCapture;

@Mixin(EntityGetter.class)
public interface EntityGetterMixin {
    // noCollision checks only list emptiness, so an empty corner must contribute no shapes.
    @Inject(method = "getEntityCollisions", cancellable = true, locals = LocalCapture.CAPTURE_FAILHARD,
        at = @At(value = "INVOKE", target = "Lcom/google/common/collect/ImmutableList;builderWithExpectedSize(I)Lcom/google/common/collect/ImmutableList$Builder;"))
    private void hollowfrost$bodyShapes(Entity mover, AABB query, CallbackInfoReturnable<List<VoxelShape>> result,
                                        Predicate<Entity> filter, List<Entity> candidates) {
        for (Entity candidate : candidates) {
            if (!(candidate.getBoundingBox() instanceof HalfTrackBounds)) continue;
            var shapes = new ArrayList<VoxelShape>();
            for (Entity other : candidates) {
                AABB box = other.getBoundingBox();
                if (box instanceof HalfTrackBounds vehicle) vehicle.appendCollisions(query.inflate(1e-7), shapes);
                else shapes.add(Shapes.create(box));
            }
            result.setReturnValue(List.copyOf(shapes));
            return;
        }
    }
}
