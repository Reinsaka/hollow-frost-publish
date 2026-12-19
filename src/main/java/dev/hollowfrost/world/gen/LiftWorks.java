package dev.hollowfrost.world.gen;

import com.mrh0.createaddition.blocks.connector.base.*;
import com.mrh0.createaddition.blocks.electric_motor.ElectricMotorBlockEntity;
import com.mrh0.createaddition.blocks.modular_accumulator.ModularAccumulatorBlockEntity;
import com.mrh0.createaddition.energy.*;
import com.simibubi.create.content.contraptions.elevator.*;
import com.simibubi.create.content.kinetics.waterwheel.WaterWheelBlockEntity;
import com.simibubi.create.content.contraptions.glue.SuperGlueEntity;
import dev.hollowfrost.HollowFrost;
import dev.hollowfrost.world.layout.WorldLayout;
import dev.hollowfrost.world.layout.WorldLayout.Lift;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.level.ChunkEvent;
import java.util.*;

public final class LiftWorks {
    private LiftWorks(){}
    public static BlockState state(String id){
        return BuiltInRegistries.BLOCK.getOptional(ResourceLocation.parse(id)).orElseThrow(
            ()->new IllegalStateException("Missing registered block "+id)).defaultBlockState();
    }
    private static BlockState face(String id,Direction dir) {
        var s=state(id);
        return s.hasProperty(BlockStateProperties.FACING)?s.setValue(BlockStateProperties.FACING,dir):
            s.setValue(BlockStateProperties.HORIZONTAL_FACING,dir);
    }
    private static BlockState connector(ConnectorMode mode){
        return state("createaddition:connector").setValue(AbstractConnectorBlock.FACING,Direction.DOWN)
                .setValue(AbstractConnectorBlock.MODE,mode);
    }
    public static void paint(ChunkContext ctx,Lift p) {
        int x=p.x(), z=p.z(), y=ctx.layout().settings().y(p.layer()), t=ctx.layout().settings().y(p.layer()+1);
        ChunkWriter w=ctx.writer();
        if(!w.intersects(x-40,z-40,x+40,z+40))return;
        TransferTower.build(ctx,p,y,t);
        headhouse(w,x,t,z,p.powered());
        // The entire moving envelope fits in one chunk. Never glue the landing contacts.
        w.fillAir(x-5,y,z-5,x+4,t+4,z+4);
        w.fill(x-5,y,z-5,x+4,y,z+4,Palette.CONCRETE_DARK);
        w.fill(x-4,y,z-4,x+3,y,z+3,Palette.CONCRETE_LIGHT);
        w.fill(x-5,y+4,z-5,x+4,y+4,z+4,IndustrialCity.IRON);
        for(int i=-4;i<=3;i++)if(i!=0)w.fill(x+i,y+4,z-4,x+i,y+4,z+3,Palette.TINTED_GLASS);
        for(int k:new int[]{-5,4}){
            for(int j:new int[]{-5,-3,2,4}){
                w.fill(x+j,y+1,z+k,x+j,y+3,z+k,IndustrialCity.RUST);
                w.fill(x+k,y+1,z+j,x+k,y+3,z+j,IndustrialCity.RUST);
            }
            for(int a:new int[]{-4,3}){
                w.set(x+k,y+1,z+a,Palette.IRON_BARS);
                w.set(x+a,y+1,z+k,Palette.IRON_BARS);
            }
        }
        if(p.wreck()){
            // No pulley, controller, contacts, motor or commissioning tag on a scrapped car.
            w.fillAir(x-5,y+2,z-5,x+1,y+4,z+2);
            w.fill(x-4,y+1,z-4,x-2,y+1,z+1,IndustrialCity.RUST);
            for(int i=-3;i<=3;i+=3){
                w.fill(x+i,t-12-2*i,z-3,x+i,t+6,z-3,Palette.CHAIN);
                w.fill(x+i,t+7,z-4,x+i,t+8,z+4,IndustrialCity.RUST);
            }
            w.fill(x-5,t,z-5,x+4,t,z-5,IndustrialCity.RUST);
            w.fill(x-5,t+1,z-5,x+4,t+1,z-5,Palette.IRON_BARS);
            return;
        }
        for(int h:new int[]{y,t}){
            w.fill(x+5,h+1,z,x+5,h+3,z,IndustrialCity.IRON);
            w.set(x+5,h+2,z,face("create:redstone_contact",Direction.WEST));
            w.set(x+5,h+2,z+1,Blocks.STONE_BUTTON.defaultBlockState()
                    .setValue(BlockStateProperties.ATTACH_FACE,AttachFace.WALL)
                    .setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.SOUTH));
            w.set(x+5,h+3,z,p.powered()?Blocks.SEA_LANTERN.defaultBlockState():Blocks.ORANGE_STAINED_GLASS.defaultBlockState());
        }
        w.set(x+4,y+2,z,face("create:redstone_contact",Direction.EAST));
        w.set(x+4,y+2,z-1,face("create:contraption_controls",Direction.WEST));
        w.fill(x+4,y+1,z-1,x+4,y+1,z,Palette.CONCRETE_LIGHT);
        w.set(x,y+4,z,IndustrialCity.IRON);
        for(int u:new int[]{-3,2})for(int v:new int[]{-3,2})w.set(x+u,y+4,z+v,IndustrialCity.LIGHT);

        // The underside of the water trough clears even the highest moving roof.
        int m=t+8;
        w.fill(x+1,m-1,z-1,x+11,m-1,z+4,Palette.CONCRETE_GRAY);
        w.fill(x+11,m-1,z+3,x+11,m-1,z+4,IndustrialCity.IRON);
        var stair=Blocks.POLISHED_ANDESITE_STAIRS.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.NORTH);
        for(int step=1;step<=7;step++) {
            w.fill(x+10,t,z+12-step,x+12,t+step-1,z+12-step,Palette.CONCRETE_GRAY);
            w.fill(x+10,t+step,z+12-step,x+12,t+step,z+12-step,stair);
        }
        if(!w.contains(x,z))return;
        w.set(x,m,z,face("create:elevator_pulley",Direction.NORTH));
        w.set(x+1,m,z,face("createaddition:electric_motor",Direction.WEST));
        w.set(x+1,m+1,z,connector(ConnectorMode.Push));
        w.set(x+3,m,z,Palette.POLISHED_ANDESITE);
        // A floor-mounted relay reads the two perpendicular sides. East puts the
        // southern lever on its input. Let the actual signal close the circuit.
        w.set(x+3,m+1,z,face("createaddition:redstone_relay",Direction.EAST).setValue(BlockStateProperties.POWERED,false));
        w.set(x+3,m,z+1,Palette.CONCRETE_LIGHT);
        w.set(x+3,m+1,z+1,Blocks.LEVER.defaultBlockState().setValue(BlockStateProperties.ATTACH_FACE,AttachFace.FLOOR)
                .setValue(BlockStateProperties.POWERED,true));
        w.set(x+5,m,z,state("createaddition:modular_accumulator"));
        if(p.powered()){
            // Four small wheels on one shaft in an enclosed falling-water channel. The alternator
            // has a real shaft and charges the south-adjacent accumulator through the FE capability.
            w.fill(x+4,m-2,z-6,x+7,m-2,z-1,Palette.DEEPSLATE_TILE);
            w.fill(x+4,m-1,z-6,x+7,m+2,z-6,Palette.CONCRETE_LIGHT);
            w.fill(x+7,m-1,z-5,x+7,m+2,z-1,Palette.TINTED_GLASS);
            w.fill(x+6,m-1,z-1,x+6,m+2,z-1,Palette.CONCRETE_LIGHT);
            w.fill(x+5,m+1,z-5,x+5,m+2,z-2,Palette.CONCRETE_LIGHT);
            w.fill(x+5,m-1,z-5,x+5,m-1,z-2,Palette.CONCRETE_LIGHT);
            w.fill(x+5,m+3,z-6,x+7,m+3,z-1,Palette.CONCRETE_LIGHT);
            w.set(x+5,m,z-1,face("createaddition:alternator",Direction.NORTH));
            for(int dz=-5;dz<=-2;dz++){
                w.set(x+5,m,z+dz,face("create:water_wheel",Direction.NORTH));
                w.set(x+6,m+2,z+dz,Palette.WATER);
                for(int dy=-1;dy<=1;dy++)w.set(x+6,m+dy,z+dz,Palette.WATER.setValue(BlockStateProperties.LEVEL,8));
                w.markFluid(x+6,m+2,z+dz);
            }
        }
        w.set(x+5,m+1,z,connector(ConnectorMode.Pull));
        w.set(x+6,m,z,p.powered()?Blocks.LIGHT_BLUE_CONCRETE.defaultBlockState():Blocks.ORANGE_CONCRETE.defaultBlockState());
        if(w.get(x,m,z).isAir())throw new IllegalStateException("Elevator outside world");
        // Only generator-created pulleys receive the one-time commissioning tag.
        var be=w.chunk().getBlockEntity(new BlockPos(x,m,z));
        if(be!=null)be.getPersistentData().putBoolean("hf_pending",true);
    }
    // Roof over the drive and a lit waiting hall. The four entrances meet the annular landing.
    private static void headhouse(ChunkWriter w,int x,int y,int z,boolean powered){
        var steel=IndustrialCity.IRON;var rust=IndustrialCity.RUST;
        var lamp=IndustrialCity.LIGHT;var wall=Palette.CONCRETE_GRAY;
        for(int a:new int[]{-6,5}){
            for(int b=-5;b<=4;b++){
                if(a<0 || b<-1 || b>2)w.fill(x+a,y+1,z+b,x+a,y+2,z+b,Palette.IRON_BARS);
                if(Math.abs(b)>3)w.fill(x+b,y+1,z+a,x+b,y+2,z+a,steel);
            }
            w.fill(x+a,y+1,z-6,x+a,y+13,z-6,rust);
            w.fill(x+a,y+1,z+5,x+a,y+13,z+5,rust);
            w.fill(x+a,y+13,z-6,x+a,y+13,z+5,steel);
            w.fill(x+a,y+1,z-5,x+a,y+1,z-2,lamp);
            w.fill(x-15,y+6,z+a,x-8,y+6,z+a,steel);
            w.fill(x-15,y+5,z+a,x-10,y+5,z+a,lamp);
        }
        // Bearings under the outside edge of the overhead water race, clear of the drive.
        w.fill(x+7,y+1,z-6,x+7,y+5,z-6,steel);
        w.fill(x+11,y+1,z-1,x+11,y+6,z-1,steel);
        for(int sign:new int[]{-1,1}){
            int a=sign*16;
            for(int i=-16;i<=16;i++){
                if(Math.abs(i)>=4){
                    w.fill(x+i,y+1,z+a,x+i,y+4,z+a,wall);
                    w.fill(x+a,y+1,z+i,x+a,y+4,z+i,wall);
                }
                var bar=i%4==0?steel:Palette.GLASS;
                w.fill(x+i,y+5,z+a,x+i,y+13,z+a,bar);
                w.fill(x+a,y+5,z+i,x+a,y+13,z+i,bar);
                if(i%8==0){
                    w.fill(x+i,y+1,z+a+sign,x+i,y+16,z+a+sign,rust);
                    w.fill(x+a+sign,y+1,z+i,x+a+sign,y+16,z+i,rust);
                }
            }
            // Preserve the street openings through each central buttress.
            w.fillAir(x-3,y+1,z+a+sign,x+3,y+5,z+a);
            w.fillAir(x+a+sign,y+1,z-3,x+a,y+5,z+3);
            w.fill(x-2,y+6,z+a,x+2,y+6,z+a,lamp);
            w.fill(x+a,y+6,z-2,x+a,y+6,z+2,lamp);
            w.fill(x-13,y+1,z+sign*12,x-6,y+1,z+sign*12,Palette.CONCRETE_LIGHT);
            w.fill(x-13,y+1,z+sign*13,x-6,y+2,z+sign*13,rust);
            w.fill(x-16,y+14,z+a,x+16,y+15,z+a,wall);
            w.fill(x+a,y+14,z-16,x+a,y+15,z+16,wall);
        }
        for(int i=-18;i<=18;i++){
            int roof=y+16+(18-Math.abs(i))/5;
            w.fill(x+i,roof-1,z-18,x+i,roof,z+18,i%5==0?steel:wall);
            if(i%5!=0)w.fill(x+i,roof+1,z-17,x+i,roof+1,z+17,Palette.SNOW_BLOCK);
            if(Math.abs(i)<4)w.fill(x+i,roof-1,z-9,x+i,roof+1,z+9,Palette.GLASS);
            if(i%6==0)w.fill(x-16,y+14,z+i,x+16,y+14,z+i,rust);
        }
        for(int a:new int[]{-12,-8}){
            int cap=y+(a==-12?34:26);
            w.fill(x+a-1,y+14,z-10,x+a+1,cap,z-8,steel);
            for(int h=y+19;h<=cap;h+=5)w.fill(x+a-1,h,z-10,x+a+1,h,z-8,rust);
            w.set(x+a,cap+1,z-9,powered?lamp:Palette.COPPER_OXIDIZED);
        }
    }
    private static final Map<ServerLevel,Set<Lift>> ACTIVE=Collections.synchronizedMap(new WeakHashMap<>());
    public static void onLoad(ChunkEvent.Load e){
        var g=HollowFrost.generator(e.getLevel());
        if(g==null)return;
        var pos=e.getChunk().getPos();
        var s=(ServerLevel)e.getLevel();
        int x=pos.getMiddleBlockX(),z=pos.getMiddleBlockZ();
        for(Lift p:g.map().local(x,z).lifts())if(!p.wreck()&&p.x()==x&&p.z()==z)
            ACTIVE.computeIfAbsent(s,k->new HashSet<>()).add(p);
    }
    public static void onUnload(ChunkEvent.Unload e){
        if(e.getLevel() instanceof ServerLevel s && ACTIVE.containsKey(s)) {
            var pos=e.getChunk().getPos();
            ACTIVE.get(s).removeIf(p->p.x()==pos.getMiddleBlockX()&&p.z()==pos.getMiddleBlockZ());
        }
    }
    public static void tick(ServerLevel s,WorldLayout map){
        if(s.getGameTime()%10!=0 || !ACTIVE.containsKey(s))return;
        for(Lift p:List.copyOf(ACTIVE.get(s))){
            int low=map.settings().y(p.layer()), hi=map.settings().y(p.layer()+1);
            BlockPos pos=new BlockPos(p.x(),hi+8,p.z());
            if(!s.isPositionEntityTicking(pos) || !(s.getBlockEntity(pos) instanceof ElevatorPulleyBlockEntity pulley))continue;
            var data=pulley.getPersistentData();
            if(data.getBoolean("hf_pending")){
                if(!(s.getBlockEntity(pos.east()) instanceof ElectricMotorBlockEntity motor)
                   || !(s.getBlockEntity(pos.east(5)) instanceof ModularAccumulatorBlockEntity battery))continue;
                var a=pos.above().east(5);var relay=pos.above().east(3);var b=pos.above().east();
                if(!(s.getBlockEntity(a) instanceof IWireNode) || !(s.getBlockEntity(b) instanceof IWireNode)
                    || !(s.getBlockEntity(relay) instanceof IWireNode))continue;
                IWireNode.connect(s,a,0,relay,0,WireType.COPPER);
                IWireNode.connect(s,relay,4,b,0,WireType.COPPER);
                s.updateNeighborsAt(relay.south(),Blocks.LEVER);
                if(p.powered()){
                    battery.getEnergy().setEnergy(battery.getEnergy().getMaxEnergyStored());
                    battery.setChanged();
                    for(int k=2;k<=5;k++)if(s.getBlockEntity(pos.east(5).north(k)) instanceof WaterWheelBlockEntity wheel)
                        wheel.determineAndApplyFlowScore();
                }
                motor.setRPM(256);
                s.addFreshEntity(new SuperGlueEntity(s,new AABB(p.x()-5,low,p.z()-5,p.x()+5,low+5,p.z()+5)));
                data.remove("hf_pending");data.putBoolean("hf_arm",true);
                data.putBoolean("hf_station",true);
                pulley.setChanged();
            }
            if(data.getBoolean("hf_arm")){
                if(pulley.running){data.remove("hf_arm");pulley.setChanged();}
                else if(pulley.getSpeed()!=0 && !pulley.assembleNextTick && pulley.getLastAssemblyException()==null)pulley.clicked();
            }
            // Only regulate the installed motor, never supply rotation or simulate motion.
            if(data.getBoolean("hf_station") && pulley.running &&
                    s.getBlockEntity(pos.east()) instanceof ElectricMotorBlockEntity motor &&
                    s.getBlockEntity(new BlockPos(p.x()+5,hi+2,p.z())) instanceof ElevatorContactBlockEntity stop &&
                    stop.columnCoords!=null){
                ElevatorColumn column=ElevatorColumn.get(s,stop.columnCoords);
                if(column!=null && column.isTargetAvailable()){
                    int target=column.getTargetedYLevel();
                    boolean rest=Math.abs(pulley.offset-(hi+5-target))<.01f;
                    // Keep the drive engaged briefly so Create can converge on its final
                    // client-side position even while neighbouring chunks are being meshed.
                    if(!rest)data.remove("hf_arrived");
                    else if(!data.getBoolean("hf_parked")){
                        if(!data.contains("hf_arrived"))data.putLong("hf_arrived",s.getGameTime());
                        if(s.getGameTime()-data.getLong("hf_arrived")<40)continue;
                    }
                    if(rest!=data.getBoolean("hf_parked")){
                        data.putBoolean("hf_parked",rest);
                        motor.setRPM(rest?0:256);
                        pulley.setChanged();
                    }
                }
            }
        }
    }
}
