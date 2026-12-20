package dev.hollowfrost.world.gen;

import com.mojang.logging.LogUtils;
import dev.hollowfrost.vehicle.HalfTrack;
import net.minecraft.world.phys.Vec3;
import com.simibubi.create.content.contraptions.actors.seat.SeatEntity;
import com.simibubi.create.content.contraptions.actors.seat.SeatBlock;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.redstone.link.IRedstoneLinkable;
import com.simibubi.create.content.redstone.link.RedstoneLinkNetworkHandler.Frequency;
import com.simibubi.create.content.redstone.link.controller.LinkedControllerServerHandler;
import com.simibubi.create.infrastructure.config.AllConfigs;
import net.createmod.catnip.data.Couple;
import java.util.List;
import java.util.Collection;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Item;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import org.joml.Vector3d;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.saveddata.SavedData;
import java.util.UUID;
import static net.minecraft.core.Direction.*;

/** One delivery per overworld. Existing Sable machines retain their original drive system. */
public final class Kettenrad extends SavedData {
    private static final String FILE="hollowfrost_kettenrad";
    private static final Factory<Kettenrad> FACTORY=new Factory<>(Kettenrad::new,Kettenrad::load);
    private UUID bike;
    private UUID driver;
    private boolean pending;
    private boolean nativeVehicle;
    private double heading=Double.NaN;
    private int trim;

    private static Kettenrad load(CompoundTag tag,HolderLookup.Provider registries) {
        var data=new Kettenrad();
        if(tag.hasUUID("Bike"))data.bike=tag.getUUID("Bike");
        data.nativeVehicle=tag.getBoolean("HalfTrack");
        data.pending=data.bike==null && tag.getBoolean("Pending");
        return data;
    }

    @Override public CompoundTag save(CompoundTag tag,HolderLookup.Provider registries) {
        if(bike!=null)tag.putUUID("Bike",bike);
        tag.putBoolean("Pending",pending);
        tag.putBoolean("HalfTrack",nativeVehicle);
        return tag;
    }

    // Only CreateSpawnPosition arms delivery. An existing save without a record
    // never gets a new machine when someone logs in, dies or moves the spawn.
    public static void schedule(ServerLevel level) {
        var data=level.getDataStorage().computeIfAbsent(FACTORY,FILE);
        if(data.bike==null){
            data.pending=true;
            data.setDirty();
        }
    }

    public static void tick(ServerLevel level,int base) {
        var data=level.getDataStorage().get(FACTORY,FILE);
        if(data==null || data.nativeVehicle)return;
        if(data.pending) {
            BlockPos bay=new BlockPos(-5,base+4,10);
            if(level.players().isEmpty() || !level.hasChunkAt(bay))return;
            data.deliver(level,bay);
            return;
        }
        var fleet=SubLevelContainer.getContainer(level);
        if(fleet!=null && data.bike!=null && fleet.getSubLevel(data.bike) instanceof ServerSubLevel body && !body.isRemoved())
            data.drive(level,body);
    }

    private void deliver(ServerLevel level,BlockPos bay) {
        HalfTrack vehicle = HalfTrack.TYPE.get().create(level);
        if (vehicle == null) return;
        for (int offset : new int[]{0, 3, -3}) {
            vehicle.moveTo(bay.getX()+.5+offset, bay.getY(), bay.getZ()+.5, 0, 0);
            if (!level.noCollision(vehicle,vehicle.getBoundingBox()) ||
                !level.noCollision(vehicle,vehicle.getBoundingBox().move(0,1,0))) continue;
            if (!level.addFreshEntity(vehicle)) return;
            bike=vehicle.getUUID();
            nativeVehicle=true;
            pending=false;
            setDirty();
            LogUtils.getLogger().info("Delivered half-track {} at {}",bike,vehicle.position());
            return;
        }
        pending=false;
        setDirty();
        LogUtils.getLogger().warn("Occupied half-track parking area at {}",bay);
    }

    // The fender hides the small seat from eye height. Board from either
    // front idler or the step above it. Leave wrench and part interactions alone.
    public static void board(PlayerInteractEvent.RightClickBlock event){
        if(event.getHand()!=InteractionHand.MAIN_HAND || !event.getItemStack().isEmpty() ||
           !(event.getEntity() instanceof ServerPlayer player) || player.isSpectator() ||
           player.isShiftKeyDown() || player.isPassenger() ||
           !(event.getLevel() instanceof ServerLevel level) ||
           dev.hollowfrost.HollowFrost.generator(level)==null)return;
        var fleet=SubLevelContainer.getContainer(level);
        if(fleet==null || !fleet.inBounds(event.getPos()))return;
        var data=level.getDataStorage().get(FACTORY,FILE);
        if(data==null || data.bike==null || !(fleet.getSubLevel(data.bike) instanceof ServerSubLevel body))return;
        var o=body.getPlot().getCenterBlock();
        var delta=event.getPos().subtract(o);
        if(delta.getZ()!=1||Math.abs(delta.getX())>2||delta.getY()<0||delta.getY()>1)return;
        var seat=o.offset(0,1,1);
        if(!(level.getBlockState(seat).getBlock() instanceof SeatBlock)||SeatBlock.isSeatOccupied(level,seat))return;
        SeatBlock.sitDown(level,seat,player);
        event.setCancellationResult(InteractionResult.SUCCESS);
        event.setCanceled(true);
    }

    private static Couple<Frequency> key(Item item){
        return Couple.create(Frequency.of(new ItemStack(Items.SNOWBALL)),Frequency.of(new ItemStack(item)));
    }
    private static final List<Couple<Frequency>> KEYS=List.of(key(Items.COAL),key(Items.CHARCOAL),
            key(Items.COPPER_INGOT),key(Items.IRON_INGOT),key(Items.REDSTONE));

    // Read live, server-validated Create handheld transmissions. Compare range
    // at the moving chassis, never against a remote Sable storage coordinate.
    public static int signals(ServerLevel level,Vec3 pos,ServerPlayer rider){
        var inputs=LinkedControllerServerHandler.receivedInputs.get(level);
        if(inputs.isEmpty())return 0;
        double range=AllConfigs.server().logistics.linkRange.get();
        int mask=0;
        for(var player:level.players()){
            Collection<?> pressed=inputs.get(player.getUUID());
            if(pressed==null||!player.isAlive()||player.isSpectator()||
                !player.isHolding(AllItems.LINKED_CONTROLLER.get())||
                player.distanceToSqr(pos.x(),pos.y(),pos.z())>=range*range)continue;
            int keys=0;
            for(Object signal:pressed)if(signal instanceof IRedstoneLinkable link&&link.getTransmittedStrength()>0){
                int index=KEYS.indexOf(link.getNetworkKey());
                if(index>=0)keys|=1<<index;
            }
            if(keys!=0&&player==rider)return keys;
            mask|=keys;
        }
        return mask;
    }

    private void drive(ServerLevel level,ServerSubLevel body) {
        BlockPos origin=body.getPlot().getCenterBlock();
        BlockPos saddle=origin.offset(0,1,1);
        ServerPlayer rider=null;
        for(var player:level.players()){
            if(player.getVehicle() instanceof SeatEntity seat && seat.blockPosition().equals(saddle)
                && player.isAlive() && !player.isSpectator()){
                rider=player;
                break;
            }
        }
        int throttle=0,turn=0;
        if(rider!=null){
            if(!rider.getUUID().equals(driver)){
                rider.displayClientMessage(Component.translatable("hollowfrost.kettenrad.controls"),true);
                var front=body.logicalPose().orientation().transform(new Vector3d(0,0,1));
                rider.lookAt(EntityAnchorArgument.Anchor.EYES,rider.getEyePosition().add(front.x,-.10,front.z));
                driver=rider.getUUID();
            }
        } else driver=null;
        var originWorld=body.logicalPose().position();
        int buttons=signals(level,new Vec3(originWorld.x(),originWorld.y(),originWorld.z()),rider);
        if((buttons&16)==0){
            throttle=switch(buttons&3){case 1->116;case 2->-78;default->0;};
            int steer=throttle==0?106:84;
            turn=switch(buttons&12){case 4->steer;case 8->-steer;default->0;};
        }
        // Trim the two shaft speeds to compensate for the offset fork and
        // uneven snow. Never impose a position, velocity or rotation on Sable.
        if(turn==0 && throttle!=0){
            var forward=body.logicalPose().orientation().transform(new Vector3d(0,0,1));
            double yaw=Math.atan2(forward.x,forward.z);
            if(Double.isNaN(heading))heading=yaw;
            double error=Math.IEEEremainder(heading-yaw,2*Math.PI);
            if(Math.abs(error)>.65) {
                heading=yaw;
                trim=0;
            } else if(level.getGameTime()%3==0){
                trim=(int)Math.clamp(Math.round(error*390),-38,38);
            }
            turn=trim;
        } else {
            heading=Double.NaN;
            trim=0;
        }
        motor(level,origin.north(2),EAST,throttle-turn);
        motor(level,origin.south(),WEST,-throttle-turn);
    }

    private static void motor(ServerLevel level,BlockPos p,Direction side,int rpm) {
        if(level.getBlockEntity(p) instanceof CreativeMotorBlockEntity motor &&
            motor.getBlockState().getValue(BlockStateProperties.FACING)==side &&
            motor.generatedSpeed.getValue()!=rpm)motor.generatedSpeed.setValue(rpm);
    }
}
