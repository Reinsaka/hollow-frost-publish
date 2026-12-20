package dev.hollowfrost.vehicle;

import dev.hollowfrost.HollowFrost;
import dev.hollowfrost.light.BeamField;
import dev.hollowfrost.world.gen.Kettenrad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

/** A server-driven half-track. Local +Z points toward the single front wheel. */
public final class HalfTrack extends Entity {
    public static final float WIDTH_SCALE = 1.2f, HEIGHT_SCALE = 1.1f;
    // Vanilla dry, level sprint at 20 TPS. Keyboard axes arrive multiplied by 0.98.
    private static final double FORWARD_SPEED = 5.612 * 1.2 / 20;
    private static final DeferredRegister<EntityType<?>> TYPES =
        DeferredRegister.create(Registries.ENTITY_TYPE, HollowFrost.MOD_ID);
    public static final Supplier<EntityType<HalfTrack>> TYPE = TYPES.register("half_track", () ->
        EntityType.Builder.<HalfTrack>of(HalfTrack::new, MobCategory.MISC)
            .sized(1.78f * WIDTH_SCALE, 1.56f * HEIGHT_SCALE).clientTrackingRange(10).updateInterval(1).build("hollowfrost:half_track"));
    private static final EntityDataAccessor<Boolean> LAMP =
        SynchedEntityData.defineId(HalfTrack.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Optional<UUID>> REAR =
        SynchedEntityData.defineId(HalfTrack.class, EntityDataSerializers.OPTIONAL_UUID);
    // Vanilla transmits headings in 1.40625 degree increments, visible at full lock.
    private static final EntityDataAccessor<Float> HEADING =
        SynchedEntityData.defineId(HalfTrack.class, EntityDataSerializers.FLOAT);
    private int lastLookTick = -1;
    private final SimpleContainer trunk = new SimpleContainer(27) {
        @Override public boolean stillValid(Player player) {
            return HalfTrack.this.isAlive() && player.distanceToSqr(HalfTrack.this) < 64;
        }
    };

    private double speed;
    private static final float MAX_TURN = 3.25f;
    private float steering;
    // After a remote turn, wait for a new horizontal look before taking the wheel back.
    private float remoteLook = Float.NaN;
    private int interpolation;
    private double targetX, targetY, targetZ;
    private float targetYaw, targetPitch;
    // Client suspension and odometer follow actual travel, including remote control.
    public float bank, previousBank, distance, previousDistance, turn, previousTurn;
    public float suspension, previousSuspension, differential, previousDifferential;

    public static void register(IEventBus bus) { TYPES.register(bus); }

    public HalfTrack(EntityType<? extends HalfTrack> type, Level level) {
        super(type, level);
        blocksBuilding = true;
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder data) {
        data.define(LAMP, true);
        data.define(REAR, Optional.empty());
        data.define(HEADING, 0f);
    }

    @Override protected void addAdditionalSaveData(CompoundTag tag) {
        ContainerHelper.saveAllItems(tag, trunk.getItems(), registryAccess());
        tag.putBoolean("Lamp", lit());
        entityData.get(REAR).ifPresent(id -> tag.putUUID("RearRider", id));
    }

    @Override protected void readAdditionalSaveData(CompoundTag tag) {
        trunk.clearContent();
        entityData.set(REAR, tag.hasUUID("RearRider") ? Optional.of(tag.getUUID("RearRider")) : Optional.empty());
        ContainerHelper.loadAllItems(tag, trunk.getItems(), registryAccess());
        entityData.set(LAMP, !tag.contains("Lamp") || tag.getBoolean("Lamp"));
    }

    public boolean lit() { return entityData.get(LAMP); }
    @Override public boolean isPickable() { return isAlive(); }
    @Override public boolean canBeCollidedWith() { return isAlive(); }
    @Override public float maxUpStep() { return 1.125f; }
    @Override protected boolean canAddPassenger(Entity rider) {
        return rider instanceof Player && getPassengers().size() < 2;
    }

    private boolean rear(Entity rider) {
        return rider.getUUID().equals(entityData.get(REAR).orElse(null));
    }

    private Entity driver() {
        for (Entity rider : getPassengers()) if (!rear(rider)) return rider;
        return null;
    }

    @Override protected void addPassenger(Entity rider) {
        // Vanilla can mount riders directly when restoring a save or via /ride.
        if (!level().isClientSide && driver() != null) entityData.set(REAR, Optional.of(rider.getUUID()));
        super.addPassenger(rider);
    }

    @Override protected void removePassenger(Entity rider) {
        if (!rear(rider)) remoteLook = Float.NaN;
        super.removePassenger(rider);
        if (!level().isClientSide && rear(rider)) entityData.set(REAR, Optional.empty());
    }

    private AABB tracks(float yaw) {
        double angle = Math.toRadians(yaw);
        double x = .83 * WIDTH_SCALE + .47 * Math.abs(Math.sin(angle));
        double z = .83 * WIDTH_SCALE + .47 * Math.abs(Math.cos(angle));
        return new AABB(getX()-x, getY(), getZ()-z, getX()+x, getY()+getBbHeight(), getZ()+z);
    }

    @Override protected AABB makeBoundingBox() {
        if (getBoundingBox() instanceof HalfTrackBounds body && body.matches(position(), getYRot())) return body;
        return new HalfTrackBounds(position(), getYRot());
    }

    private Vec3 forward() { return Vec3.directionFromRotation(0, getYRot()); }

    // Match the renderer's roll, pitch and yaw, in that order, around the axle.
    private Vec3 mountPoint(double y, double z) {
        return new Vec3(0, y * HEIGHT_SCALE, z).zRot(-bank * Mth.DEG_TO_RAD)
            .xRot(-getXRot() * Mth.DEG_TO_RAD).yRot(-getYRot() * Mth.DEG_TO_RAD)
            .add(0, suspension, 0);
    }

    @Override protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions size, float scale) {
        return rear(passenger) ? mountPoint(1.08, -.625) : mountPoint(.97, .5);
    }

    @Override protected void positionRider(Entity rider, MoveFunction move) {
        super.positionRider(rider, move);
        if (!level().isClientSide || !(rider instanceof Player player)) return;
        // ClientLevel saves the passenger's old pose AFTER the vehicle ticks.
        // The driver's world-space look is the steering target. Only the rear
        // passenger rides along with chassis turns, or yaw would feed back.
        if (player.isLocalPlayer() && rear(player) && lastLookTick != tickCount) {
            lastLookTick = tickCount;
            float rotation = Mth.wrapDegrees(getYRot() - yRotO);
            player.setYRot(player.getYRot() + rotation);
            player.setYHeadRot(player.getYRot());
            player.yHeadRotO = player.yHeadRot - Mth.wrapDegrees(player.yHeadRot - player.yHeadRotO);
        }
        player.yBodyRot = getYRot();
        player.yBodyRotO = yRotO;
    }

    @Override public Vec3 getDismountLocationForPassenger(LivingEntity rider) {
        var side = forward().yRot(Mth.HALF_PI);
        for (int sign : new int[]{1,-1}) {
            var point = position().add(side.scale(sign * 2.0));
            double y = ground(point);
            if (Math.abs(y-getY()) > 1.2) continue;
            var feet = new Vec3(point.x, y, point.z);
            var box = rider.getDimensions(Pose.STANDING).makeBoundingBox(feet);
            if (level().noCollision(rider, box) && getBoundingBox() instanceof HalfTrackBounds bounds
                && !bounds.intersectsBody(box)) return feet;
        }
        return super.getDismountLocationForPassenger(rider);
    }

    private InteractionResult openCargo(Player player) {
        if (!level().isClientSide) {
            player.openMenu(new SimpleMenuProvider((id, inventory, owner) ->
                ChestMenu.threeRows(id, inventory, trunk), Component.translatable("hollowfrost.half_track.cargo")));
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override public InteractionResult interactAt(Player player, Vec3 hit, InteractionHand hand) {
        if (player.isSecondaryUseActive()) return openCargo(player);
        Vec3 local = hit.yRot(getYRot() * Mth.DEG_TO_RAD);
        double z = local.z, x = Math.abs(local.x);
        if (z >= -1.67 && z < -1.015 && x <= .61 && hit.y > .89) return openCargo(player);
        if (z > 1.02 && hit.y > .96 * HEIGHT_SCALE && x < .38 * WIDTH_SCALE) {
            if (!level().isClientSide) entityData.set(LAMP, !lit());
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        return board(player, z < -.15);
    }

    @Override public InteractionResult interact(Player player, InteractionHand hand) {
        return player.isSecondaryUseActive() ? openCargo(player) : board(player, false);
    }

    private InteractionResult board(Player player, boolean preferRear) {
        if (!canAddPassenger(player) || player.isPassenger()) return InteractionResult.PASS;
        if (level().isClientSide) return InteractionResult.SUCCESS;
        boolean takeRear = driver() != null || (preferRear && getPassengers().isEmpty());
        Optional<UUID> old = entityData.get(REAR);
        if (takeRear) entityData.set(REAR, Optional.of(player.getUUID()));
        else if (getPassengers().isEmpty()) entityData.set(REAR, Optional.empty());
        if (!player.startRiding(this)) {
            entityData.set(REAR, old);
            return InteractionResult.PASS;
        }
        positionRider(player);
        player.setYRot(getYRot());
        player.setYHeadRot(getYRot());
        if (player instanceof ServerPlayer serverPlayer)
            serverPlayer.connection.teleport(player.getX(), player.getY(), player.getZ(), getYRot(), 0);
        player.displayClientMessage(Component.translatable(takeRear
            ? "hollowfrost.half_track.rear" : "hollowfrost.half_track.hint"), true);
        return InteractionResult.CONSUME;
    }

    // Vanilla sends the mounted player's look and throttle to the server.
    // Never use the rear passenger's view or the camera's vertical angle.
    private void drive(ServerLevel level) {
        ServerPlayer driver = driver() instanceof ServerPlayer p ? p : null;
        int buttons = Kettenrad.signals(level, position(), driver);
        // Server-side input decays again (0.98²) between keyboard packets.
        float throttle = driver == null ? 0 : Math.abs(driver.zza) >= .96f
            ? Math.signum(driver.zza) : driver.zza / .98f;
        boolean brake = (buttons & 16) != 0;
        boolean remote = brake || (buttons != 0 && Math.abs(throttle) < .01f);
        float targetTurn = 0;
        boolean mouse = false;
        if (remote) {
            throttle = (buttons & 1) - ((buttons >> 1) & 1);
            targetTurn = MAX_TURN * (((buttons >> 3) & 1) - ((buttons >> 2) & 1));
            if (driver != null) remoteLook = driver.getYRot();
        } else if (driver != null && driver.getYRot() != remoteLook) {
            remoteLook = Float.NaN;
            mouse = true;
            targetTurn = Mth.clamp(Mth.wrapDegrees(driver.getYRot() - getYRot()), -MAX_TURN, MAX_TURN);
        }
        if (brake) {
            speed = 0;
            throttle = steering = targetTurn = 0;
        }
        double goal = throttle * (throttle < 0 ? .19 : FORWARD_SPEED);
        if (isInWater()) goal *= .25;
        if (onGround()) {
            double rate = Math.abs(goal) < .01 ? .042 : .022;
            speed += Mth.clamp(goal - speed, -rate, rate);
            steering = Mth.approach(steering, targetTurn, .95f);
            // Stop exactly on the requested heading, even after a sudden reversal.
            if (mouse) steering = Mth.clamp(steering, Math.min(0, targetTurn), Math.max(0, targetTurn));
            float yaw = getYRot() + steering;
            if (level.noCollision(this, tracks(yaw).deflate(1e-5))) {
                setYRot(yaw);
            }
        }
        Vec3 flat = forward().scale(speed);
        double drop = Math.max(-1.6, getDeltaMovement().y - .08);
        var motion = new Vec3(flat.x, drop, flat.z);
        if (!level.hasChunksAt(BlockPos.containing(getX()-2, getY(), getZ()-2),
                               BlockPos.containing(getX()+2, getY(), getZ()+2))) {
            speed = 0;
            setDeltaMovement(Vec3.ZERO);
            return;
        }
        setDeltaMovement(motion);
        // Only the tracks support the vehicle on terrain, never the overhanging stairs.
        AABB previous = getBoundingBox();
        setBoundingBox(tracks(getYRot()));
        try {
            move(MoverType.SELF, motion);
        } finally {
            setBoundingBox(previous instanceof HalfTrackBounds body && body.matches(position(), getYRot())
                ? previous : makeBoundingBox());
        }
        if (horizontalCollision) speed *= .3;
        setDeltaMovement(flat.x, onGround() ? 0 : drop, flat.z);
    }

    /** Sample actual collision tops including partial snow and slabs, without loading terrain. */
    private double ground(Vec3 point) {
        BlockPos pos = BlockPos.containing(point.x, getY()+1.1, point.z);
        if (!level().hasChunkAt(pos)) return getY();
        for (int i=0; i<5; i++, pos=pos.below()) {
            var shape = level().getBlockState(pos).getCollisionShape(level(), pos);
            if (!shape.isEmpty()) {
                double top = pos.getY() + shape.max(Direction.Axis.Y);
                if (top <= getY()+1.13) return top;
            }
        }
        return getY()-2;
    }

    private void followTerrain() {
        Vec3 ahead = forward().scale(1.33);
        Vec3 side = forward().yRot(Mth.HALF_PI).scale(.67 * WIDTH_SCALE);
        Vec3 left = position().add(side), right = position().subtract(side);
        double frontLeft = ground(left.add(ahead)), frontRight = ground(right.add(ahead));
        double backLeft = ground(left.subtract(ahead)), backRight = ground(right.subtract(ahead));
        double slope = Math.atan2(backLeft+backRight-frontLeft-frontRight, 5.32);
        double camber = Math.atan2(frontLeft+backLeft-frontRight-backRight, 2.68 * WIDTH_SCALE);
        if (!level().isClientSide) {
            float target = onGround() || getDeltaMovement().y > -.45
                ? Mth.clamp((float)Math.toDegrees(slope), -22, 22) : 0;
            setXRot(Mth.approach(getXRot(), target, 3.5f));
        }
        bank = Mth.approach(bank, Mth.clamp((float)Math.toDegrees(camber), -10, 10), 2);
        double floor = (frontLeft+frontRight+backLeft+backRight)*.25;
        suspension = Mth.approach(suspension, (float)Mth.clamp(floor-getY(), -.36, .12), .085f);
    }

    @Override public void tick() {
        super.tick();
        previousBank = bank;
        previousSuspension = suspension;
        double previousY = getY();
        if (level() instanceof ServerLevel server) {
            drive(server);
            entityData.set(HEADING, getYRot());
        }
        else interpolate();
        // Absorb the first part of a collision step, then settle onto the sampled slope.
        suspension = Mth.clamp(suspension - (float)(getY()-previousY), -.50f, .22f);
        followTerrain();
        BeamField field = BeamField.of(level());
        if (lit()) {
            Vec3 lamp = position().add(mountPoint(1.27, 1.49));
            field.headlight(getUUID(), lamp, Vec3.directionFromRotation(getXRot()+10, getYRot()));
        } else field.removeHeadlight(getUUID());
    }

    @Override public void onRemovedFromLevel() {
        BeamField.of(level()).removeHeadlight(getUUID());
        super.onRemovedFromLevel();
    }

    @Override public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps) {
        targetX=x;
        targetY=y;
        targetZ=z;
        targetYaw=yaw;
        targetPitch=pitch;
        interpolation=3;
    }
    @Override public double lerpTargetX() { return interpolation > 0 ? targetX : getX(); }
    @Override public double lerpTargetY() { return interpolation > 0 ? targetY : getY(); }
    @Override public double lerpTargetZ() { return interpolation > 0 ? targetZ : getZ(); }
    @Override public float lerpTargetYRot() { return interpolation > 0 ? targetYaw : getYRot(); }
    @Override public float lerpTargetXRot() { return interpolation > 0 ? targetPitch : getXRot(); }

    private void interpolate() {
        previousDistance = distance;
        previousTurn = turn;
        previousDifferential = differential;
        float rotation = 0;
        if (interpolation > 0) {
            Vec3 before = position();
            float alpha = 1f / interpolation--;
            float heading = entityData.get(HEADING);
            // Fall back to the packet on spawn/teleport before the metadata arrives.
            if (Math.abs(Mth.wrapDegrees(heading - targetYaw)) > 1.5f) heading = targetYaw;
            rotation = Mth.wrapDegrees(heading - getYRot()) * alpha;
            setYRot(getYRot()+rotation);
            differential += 10 * WIDTH_SCALE * (float)Math.toRadians(rotation);
            setXRot(Mth.lerp(alpha, getXRot(), targetPitch));
            setPos(before.lerp(new Vec3(targetX,targetY,targetZ), alpha));
            distance += (float)position().subtract(before).dot(forward());
        }
        else {
            // A small stationary adjustment can change HEADING without crossing
            // the threshold for a vanilla rotation packet.
            float delta = Mth.wrapDegrees(entityData.get(HEADING) - getYRot());
            if (Math.abs(delta) < 1.5f && delta != 0) {
                rotation = delta;
                setYRot(getYRot() + rotation);
                setBoundingBox(makeBoundingBox());
                differential += 10 * WIDTH_SCALE * (float)Math.toRadians(rotation);
            }
        }
        turn = Mth.approach(turn, Mth.clamp(rotation*6, -22, 22), 4);
    }
}
