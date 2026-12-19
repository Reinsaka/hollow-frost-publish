package dev.hollowfrost.world.gen;

import com.mojang.logging.LogUtils;
import com.simibubi.create.content.contraptions.actors.seat.SeatEntity;
import com.simibubi.create.content.contraptions.actors.seat.SeatBlock;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;
import dev.qwxon.tracks.content.blocks.sable_track.SableTrackBlockEntity;
import dev.ryanhcode.offroad.content.blocks.wheel_mount.WheelMountBlockEntity;
import dev.ryanhcode.sable.api.SubLevelAssemblyHelper;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.redstone.link.IRedstoneLinkable;
import com.simibubi.create.content.redstone.link.RedstoneLinkNetworkHandler.Frequency;
import com.simibubi.create.content.redstone.link.controller.LinkedControllerServerHandler;
import com.simibubi.create.infrastructure.config.AllConfigs;
import com.copycatsplus.copycats.foundation.copycat.ICopycatBlockEntity;
import com.copycatsplus.copycats.content.copycat.slope.CopycatSlopeBlock;
import net.createmod.catnip.data.Couple;
import java.util.List;
import java.util.Collection;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Item;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.math.BoundingBox3i;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import org.joml.Vector3d;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.saveddata.SavedData;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import static dev.hollowfrost.world.gen.LiftWorks.state;
import static net.minecraft.core.Direction.*;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;

/** One preassembled, south-facing half-track per new overworld. Only the
 * chassis UUID is persistent here. Sable owns the blocks, pose and movement. */
public final class Kettenrad extends SavedData {
    private static final String FILE="hollowfrost_kettenrad";
    private static final Factory<Kettenrad> FACTORY=new Factory<>(Kettenrad::new,Kettenrad::load);
    private UUID bike;
    private UUID driver;
    private boolean pending;
    private double heading=Double.NaN;
    private int trim;

    private static Kettenrad load(CompoundTag tag,HolderLookup.Provider registries) {
        var data=new Kettenrad();
        if(tag.hasUUID("Bike"))data.bike=tag.getUUID("Bike");
        data.pending=data.bike==null && tag.getBoolean("Pending");
        return data;
    }

    @Override public CompoundTag save(CompoundTag tag,HolderLookup.Provider registries) {
        if(bike!=null)tag.putUUID("Bike",bike);
        tag.putBoolean("Pending",pending);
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
        if(data==null || (!data.pending && data.bike==null))return;
        var fleet=SubLevelContainer.getContainer(level);
        if(fleet==null)return;
        if(data.pending) {
            BlockPos bay=new BlockPos(-5,base+4,10);
            if(level.players().isEmpty() || !level.hasChunkAt(bay))return;
            data.pending=false;
            data.setDirty();
            data.assemble(level,bay);
        }
        if(data.bike!=null && fleet.getSubLevel(data.bike) instanceof ServerSubLevel body && !body.isRemoved())
            data.drive(level,body);
    }

    private static BlockState facing(String name,Direction dir) {
        return state(name).setValue(HORIZONTAL_FACING,dir);
    }

    private static ItemStack part(String name) {
        return new ItemStack(BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(name)).orElseThrow());
    }

    private void assemble(ServerLevel level, BlockPos bay) {
        // Both belts are continuous. Motors are staggered to isolate the two
        // shafts within a single-block spine. The front fork holds a free tire.
        Map<BlockPos,BlockState> frame=new LinkedHashMap<>();
        for(int z=-2;z<=1;z++){
            frame.put(bay.offset(-1,0,z),facing("tracks:track_mount",WEST));
            frame.put(bay.offset(1,0,z),facing("tracks:track_mount",EAST));
        }
        frame.put(bay.north(2),state("create:creative_motor").setValue(BlockStateProperties.FACING,EAST));
        frame.put(bay.north(),state("create:railway_casing"));
        frame.put(bay,state("create:andesite_casing"));
        frame.put(bay.south(),state("create:creative_motor").setValue(BlockStateProperties.FACING,WEST));
        // Pale stepped hull with pitched shoulders, handlebars and a single-centre tire.
        var slab=Blocks.END_STONE_BRICK_SLAB.defaultBlockState();
        var plate=Blocks.END_STONE_BRICKS.defaultBlockState();
        var slope=state("copycats:copycat_slope").setValue(CopycatSlopeBlock.FACING,NORTH);
        frame.put(bay.south(2),plate);
        frame.put(bay.offset(-1,0,2),state("create:metal_girder"));
        frame.put(bay.offset(-1,0,3),facing("offroad:wheel_mount",EAST));
        frame.put(bay.offset(0,1,1),state("create:gray_seat"));
        frame.put(bay.offset(0,1,2),slab);
        frame.put(bay.offset(0,1,3),slope);
        frame.put(bay.offset(0,1,-2),slab);
        frame.put(bay.offset(0,1,-1),plate);
        frame.put(bay.above(),facing("minecraft:end_stone_brick_stairs",NORTH));
        frame.put(bay.north(3),facing("minecraft:end_stone_brick_stairs",SOUTH));
        frame.put(bay.offset(-1,1,-2),state("create:gray_seat"));
        frame.put(bay.offset(1,1,-2),Blocks.BLACK_WOOL.defaultBlockState());
        var grip=state("create:shaft").setValue(BlockStateProperties.AXIS,Axis.X);
        for(int x:new int[]{-1,1}){
            frame.put(bay.offset(x,1,2),grip);
            frame.put(bay.offset(x,1,-1),plate);
            frame.put(bay.offset(x,1,0),slope);
            for(int z=-2;z<=1;z++) frame.put(bay.offset(2*x,1,z),slab);
            frame.put(bay.offset(2*x,1,2),slope);

        }
        var bounds=new BoundingBox3i(bay.offset(-2,0,-3),bay.offset(2,2,4));
        for(var p:BlockPos.betweenClosed(bay.offset(-2,0,-3),bay.offset(2,2,4))){
            if(!level.getBlockState(p).isAir()){
                LogUtils.getLogger().warn("Skipped snow bike, occupied parking bay at {}",p);
                return;
            }
        }
        frame.forEach((pos,state)->level.setBlock(pos,state,2));
        ServerSubLevel body=SubLevelAssemblyHelper.assembleBlocks(level,bay,frame.keySet(),bounds);
        bike=body.getUniqueId();
        body.setName("Kettenrad");
        BlockPos origin=body.getPlot().getCenterBlock();
        for(int x:new int[]{-1,1}){
            for(int z=-2;z<=1;z++){
                var mount=(SableTrackBlockEntity)level.getBlockEntity(origin.offset(x,0,z));
                mount.setHeldItem(part(z==-2 || z==1?"tracks:small_track_drive_wheel":"tracks:small_suspension_track"));
            }
            var track=(SableTrackBlockEntity)level.getBlockEntity(origin.offset(x,0,0));
            track.adjustTuning("spring",-10);
            track.adjustTuning("grip",-12);
            track.adjustTuning("drive",2);
        }
        for(var entry:frame.entrySet())if(entry.getValue()==slope){
            var p=origin.offset(entry.getKey().subtract(bay));
            if(level.getBlockEntity(p) instanceof ICopycatBlockEntity skin){
                skin.setMaterial(plate);
                skin.setConsumedItem(new ItemStack(Blocks.END_STONE_BRICKS));
            }
        }
        var fork=(WheelMountBlockEntity)level.getBlockEntity(origin.offset(-1,0,3));
        fork.getInventory().setItem(0,part("offroad:tire"));
        fork.onStackChanged();
        LogUtils.getLogger().info("Assembled Kettenrad {} outside the shelter at {}",bike,bay);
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
    private static int signals(ServerLevel level,ServerSubLevel body,ServerPlayer rider){
        var inputs=LinkedControllerServerHandler.receivedInputs.get(level);
        if(inputs.isEmpty())return 0;
        var pos=body.logicalPose().position();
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
        int buttons=signals(level,body,rider);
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
