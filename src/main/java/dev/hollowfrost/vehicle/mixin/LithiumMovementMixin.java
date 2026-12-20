package dev.hollowfrost.vehicle.mixin;

import dev.hollowfrost.vehicle.HalfTrackBounds;
import java.util.List;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Lithium 0.15 also collects movement shapes directly, bypassing EntityGetter. */
@Pseudo
@Mixin(targets = "net.caffeinemc.mods.lithium.common.entity.LithiumEntityCollisions", remap = false)
abstract class LithiumMovementMixin {
    @Redirect(method = "appendEntityCollisions", require = 0, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/phys/shapes/Shapes;create(Lnet/minecraft/world/phys/AABB;)Lnet/minecraft/world/phys/shapes/VoxelShape;"))
    private static VoxelShape hollowfrost$vehicleParts(AABB box, List<VoxelShape> shapes,
                                                       Level level, Entity mover, AABB query) {
        if (!(box instanceof HalfTrackBounds body)) return Shapes.create(box);
        int start = shapes.size();
        body.appendCollisions(query.inflate(1e-7), shapes);
        // The original caller still performs one List.add after this invocation.
        return shapes.size() == start ? Shapes.empty() : shapes.removeLast();
    }
}
