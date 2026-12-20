package dev.hollowfrost.vehicle;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Broad phase only. Picking uses local boxes and pedestrian collisions use their rotated outlines. */
public final class HalfTrackBounds extends AABB {
    // The lowest tread also works when the snow under the tracks is higher than the approach.
    public static final int STEP_COUNT = 3;
    public static final double STEP_DEPTH = 5.0 / 16, TAIL = -41.0 / 16;
    public static double stepTop(int index) { return .25 + .375 * index; }
    private static AABB tread(int index) {
        double z = TAIL + index * STEP_DEPTH;
        return new AABB(-.75, 0, z, .75, stepTop(index), z + STEP_DEPTH);
    }

    private static final AABB[] PARTS = {
        tread(0), tread(1), tread(2),
        new AABB(-.59, .93, -1.665, .59, 1.51, -1.015), // trunk
        new AABB(-1.01, 0, -1.4375, 1.01, 1.24, -.04), // panniers
        new AABB(-.94, 0, -.04, .94, 1.09, .94),
        new AABB(-.22, 0, .94, .22, .96, 1.90), // wheel
        new AABB(-.27, .96, .94, .27, 1.61, 1.51) // fork and lamp
    };
    private final Vec3 origin;
    private final float angle;
    private List<AABB> collision;

    HalfTrackBounds(Vec3 origin, float yaw) {
        this(origin, yaw * Mth.DEG_TO_RAD, Math.abs(Mth.sin(yaw * Mth.DEG_TO_RAD)),
             Math.abs(Mth.cos(yaw * Mth.DEG_TO_RAD)));
    }

    private HalfTrackBounds(Vec3 p, float angle, double s, double c) {
        super(p.x - 1.02*c + TAIL*s, p.y, p.z - 1.02*s + TAIL*c,
              p.x + 1.02*c - TAIL*s, p.y + 1.62, p.z + 1.02*s - TAIL*c);
        this.origin = p;
        this.angle = angle;
    }

    boolean matches(Vec3 position, float yaw) {
        return origin.equals(position) && angle == yaw * Mth.DEG_TO_RAD;
    }

    private Vec3 local(Vec3 world) { return world.subtract(origin).yRot(angle); }

    @Override public AABB inflate(double amount) {
        return amount == 0 ? this : super.inflate(amount);
    }

    @Override public boolean contains(Vec3 world) {
        Vec3 p = local(world);
        for (AABB box : PARTS) if (box.contains(p)) return true;
        return false;
    }

    @Override public Optional<Vec3> clip(Vec3 start, Vec3 end) {
        Vec3 a = local(start), b = local(end), nearest = null;
        for (AABB box : PARTS) {
            var hit = box.clip(a, b);
            if (hit.isPresent() && (nearest == null || a.distanceToSqr(hit.get()) < a.distanceToSqr(nearest)))
                nearest = hit.get();
        }
        return nearest == null ? Optional.empty() : Optional.of(nearest.yRot(-angle).add(origin));
    }

    public boolean intersectsBody(AABB box) {
        for (AABB band : bands()) if (band.intersects(box)) return true;
        return false;
    }

    public void appendCollisions(AABB query, List<VoxelShape> output) {
        for (AABB band : bands()) if (band.intersects(query)) output.add(Shapes.create(band));
    }

    private List<AABB> bands() {
        if (collision != null) return collision;
        var result = new ArrayList<AABB>();
        double c = Mth.cos(angle), s = Mth.sin(angle);
        for (AABB part : PARTS) {
            Vec3 center = part.getCenter().yRot(-angle).add(origin);
            double w = part.getXsize() * .5, d = part.getZsize() * .5;
            double depth = Math.abs(w*s) + Math.abs(d*c);
            // At cardinal headings one box per part is exact. Otherwise intersect
            // horizontal strips with both pairs of sides of the oriented rectangle.
            int n = Math.min(Math.abs(s), Math.abs(c)) < 1e-5 ? 1 : Mth.ceil(depth * 64);
            double dz = 2 * depth / n;
            for (int i = 0; i < n; i++) {
                double z = (i + .5) * dz - depth;
                double lo, hi;
                if (n == 1) {
                    hi = Math.abs(w*c) + Math.abs(d*s);
                    lo = -hi;
                } else {
                    double x1 = -s*z/c, x2 = c*z/s;
                    lo = Math.max(x1 - Math.abs(w/c), x2 - Math.abs(d/s));
                    hi = Math.min(x1 + Math.abs(w/c), x2 + Math.abs(d/s));
                }
                if (hi <= lo) continue;
                var band = new AABB(center.x + lo, origin.y + part.minY, center.z - depth + i*dz,
                                      center.x + hi, origin.y + part.maxY, center.z - depth + (i+1)*dz);
                result.add(band);
            }
        }
        return collision = result;
    }
}
