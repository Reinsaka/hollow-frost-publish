package dev.hollowfrost.light;

import dev.hollowfrost.HollowFrost;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.*;
import java.util.function.Supplier;

public final class Searchlight extends Block implements EntityBlock {
    private static final DeferredRegister.Blocks BLOCKS=DeferredRegister.createBlocks(HollowFrost.MOD_ID);
    private static final DeferredRegister.Items ITEMS=DeferredRegister.createItems(HollowFrost.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> TYPES=DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE,HollowFrost.MOD_ID);
    public static final DeferredBlock<Searchlight> BLOCK=BLOCKS.register("searchlight",Searchlight::new);
    public static final DeferredItem<BlockItem> ITEM=ITEMS.registerSimpleBlockItem(BLOCK);
    public static final Supplier<BlockEntityType<Head>> TYPE=TYPES.register("searchlight",
        ()->BlockEntityType.Builder.of(Head::new,BLOCK.get()).build(null));
    private static final VoxelShape SHAPE=Shapes.or(box(1,0,1,15,3,15),box(1,3,1,15,15,15));

    public static void register(IEventBus bus){
        BLOCKS.register(bus);ITEMS.register(bus);TYPES.register(bus);
        bus.addListener(Searchlight::addItems);
        BeamField.register();
    }
    private static void addItems(BuildCreativeModeTabContentsEvent event){
        if(event.getTabKey().location().equals(net.minecraft.resources.ResourceLocation.withDefaultNamespace("functional_blocks")))event.accept(ITEM.get());
    }
    private Searchlight(){
        super(Properties.of().mapColor(MapColor.METAL).strength(3.5f,6).sound(SoundType.LANTERN)
            .noOcclusion().requiresCorrectToolForDrops());
    }
    @Override public void appendHoverText(ItemStack stack,Item.TooltipContext context,java.util.List<Component> tips,TooltipFlag flag){
        tips.add(Component.translatable("hollowfrost.searchlight.tip").withStyle(net.minecraft.ChatFormatting.GRAY));
        tips.add(Component.translatable("hollowfrost.searchlight.power").withStyle(net.minecraft.ChatFormatting.GRAY));
    }
    @Override protected VoxelShape getShape(BlockState state,BlockGetter view,BlockPos pos,CollisionContext ctx){return SHAPE;}
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state){return new Head(pos,state);}
    @Override public void setPlacedBy(Level level,BlockPos pos,BlockState state,LivingEntity placer,ItemStack stack){
        super.setPlacedBy(level,pos,state,placer,stack);
        if(!level.isClientSide&&level.getBlockEntity(pos) instanceof Head head)
            head.aim(placer==null?0:Math.round(placer.getYRot()/15f),0);
    }
    @Override protected void neighborChanged(BlockState state,Level level,BlockPos pos,Block other,BlockPos from,boolean piston){
        if(!level.isClientSide&&level.getBlockEntity(pos) instanceof Head head)head.power();
    }
    @Override protected InteractionResult useWithoutItem(BlockState s,Level level,BlockPos p,Player player,BlockHitResult hit){
        if(!player.getMainHandItem().isEmpty())return InteractionResult.PASS;
        if(!level.isClientSide&&level.getBlockEntity(p) instanceof Head head){
            if(player.isShiftKeyDown())head.aim(head.yaw,head.pitch==-6?6:head.pitch-1);
            else head.aim(head.yaw+1,head.pitch);
            player.displayClientMessage(Component.translatable("hollowfrost.searchlight.angles",head.yaw*15,head.pitch*15),true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    public static final class Head extends BlockEntity {
        private int yaw,pitch;
        private boolean disabled;
        public Head(BlockPos pos,BlockState state){super(TYPE.get(),pos,state);}
        public int yaw(){return yaw*15;}
        public int pitch(){return pitch*15;}
        public boolean on(){return !disabled;}
        public void aim(int horizontal,int elevation){
            yaw=Math.floorMod(horizontal,24);pitch=Math.clamp(elevation,-6,6);
            disabled=level.hasNeighborSignal(worldPosition);
            sync();
        }
        private void power(){
            if(disabled!=level.hasNeighborSignal(worldPosition)){disabled=!disabled;sync();}
        }
        private void sync(){
            setChanged();
            BeamField.of(level).refresh(this);
            level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),Block.UPDATE_CLIENTS);
        }
        @Override public void onLoad(){
            super.onLoad();
            if(!level.isClientSide)power();
            BeamField.of(level).refresh(this);
        }
        @Override public void setRemoved(){
            if(level!=null)BeamField.of(level).remove(this);
            super.setRemoved();
        }
        @Override public void onChunkUnloaded(){
            if(level!=null)BeamField.of(level).remove(this);
            super.onChunkUnloaded();
        }
        @Override protected void saveAdditional(CompoundTag tag,HolderLookup.Provider reg){
            super.saveAdditional(tag,reg);
            tag.putByte("Azimuth",(byte)yaw);tag.putByte("Elevation",(byte)pitch);tag.putBoolean("Off",disabled);
        }
        @Override protected void loadAdditional(CompoundTag tag,HolderLookup.Provider reg){
            super.loadAdditional(tag,reg);
            yaw=Math.floorMod(tag.getByte("Azimuth"),24);
            pitch=Math.clamp((int)tag.getByte("Elevation"),-6,6);disabled=tag.getBoolean("Off");
            if(level!=null&&!isRemoved())BeamField.of(level).refresh(this);
        }
        @Override public CompoundTag getUpdateTag(HolderLookup.Provider reg){return saveWithoutMetadata(reg);}
        @Override public ClientboundBlockEntityDataPacket getUpdatePacket(){return ClientboundBlockEntityDataPacket.create(this);}
    }
}
