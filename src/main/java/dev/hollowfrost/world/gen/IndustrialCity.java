package dev.hollowfrost.world.gen;

import dev.hollowfrost.ModLootTables;
import dev.hollowfrost.world.layout.*;
import dev.hollowfrost.world.layout.WorldLayout.*;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;
import static dev.hollowfrost.world.gen.Palette.*;
import static dev.hollowfrost.world.layout.WorldLayout.*;

public final class IndustrialCity {
    private IndustrialCity(){}
    static final BlockState IRON=LiftWorks.state("create:industrial_iron_block");
    static final BlockState RUST=LiftWorks.state("create:weathered_iron_block");
    static final BlockState LIGHT=Blocks.OCHRE_FROGLIGHT.defaultBlockState();
    static final BlockState TRACK=LiftWorks.state("create:railway_casing");
    public static void paint(ChunkContext c) {
        WorldLayout m=c.layout();
        ChunkWriter w=c.writer();
        District d=m.local(c.minX(),c.minZ());
        for(int l=0;l<3;l++){
            int y=m.settings().y(l);
            if(l>0 && Math.hypot(c.minX(),c.minZ())<threshold(l)-24)continue;
            int range=d.half(l)+16;
            CityPlan plan=d.half(l)>0 && w.intersects(d.x()-range,d.z()-range,d.x()+range,d.z()+range)?m.plan(d,l):null;
            if(plan==null && l==0){ApproachRoads.paint(c,d,l);Outskirts.paint(c,l);continue;}
            var roads=plan==null?null:plan.streets.bin(c.minX(),c.minZ());
            int min=threshold(l);
            for(int z=c.minZ();z<=c.maxZ();z++)for(int x=c.minX();x<=c.maxX();x++){
                boolean city=d.contains(x,z,l);
                if(l>0){
                    if((long)x*x+(long)z*z<(long)min*min)continue;
                    double rim=plan==null?1000:plan.pitDistance(x,z);
                    if(rim<0)continue;
                    UpperWorks.paint(c,d,l,x,y,z,city,rim);
                }
                if(!city)continue;
                // The constructed floor will completely replace the ambient street
                // surface here, including snow. Do not sample both noise fields.
                if(plan!=null){
                    var f=plan.fabric;
                    int i=f.index(x,z);
                    if(f.owner[i]!=0||(f.ways.decks[i]&1)!=0)continue;
                }
                double road=CityPlan.Network.distance(roads,x,z);
                double edge=Math.hypot(x-d.x(),z-d.z());
                if(edge>d.half(l)*.66){
                    double border=d.edge(x-d.x(),z-d.z(),l)-edge;
                    if(border<68+54*m.noise().value(x/87.,z/76.,910+l) && road>1.5){
                        w.set(x,y,z,SNOW_BLOCK);
                        continue;
                    }
                }

                double drift=m.noise().value(x/17.,z/29.,614+l)*.72+m.noise().value(x/6.,z/7.,647)*.28;
                long s=PosHash.hash(d.seed(),x,z,310+l);
                BlockState surface=road<0?CONCRETE_DARK:road<1?CONCRETE_LIGHT:drift>.54?SNOW_BLOCK:
                    drift<-.61?CONCRETE_DARK:l==2?CONCRETE_LIGHT:CONCRETE_GRAY;
                w.set(x,y,z,surface);
                if(drift>(road<0?.44:-.18))w.snowLayer(x,y+1,z,Math.clamp((int)(2+drift*5)+pick(s,2),1,8));
                if(road>=1 && road<2 && pick(s,77)==0){
                    w.fill(x,y+1,z,x,y+5,z,IRON_BARS);w.set(x,y+6,z,LIGHT);
                }
            }
            ApproachRoads.paint(c,d,l);
            Outskirts.paint(c,l);
            if(plan==null)continue;
            rail(c,d,l,y);
            StackRoads.paint(c,plan.fabric);
            if(plan.fabric.memorial())MemorialRanks.paint(c,plan.fabric);
            else StreetCourts.paint(c,plan.fabric);

        }
        for(Lift p:d.lifts())LiftWorks.paint(c,p);
    }
    public static boolean hasStation(District d,int layer,int section){
        if(d.half(layer)==0)return false;
        int v=section*40+22;
        if(Math.abs(v)>d.half(layer)*.75-12 || d.channel(d.wx(d.railOffset(layer),v,layer),d.wz(d.railOffset(layer),v,layer),layer,40))return false;
        int group=Math.floorDiv(section,4);
        return Math.floorMod(section,4)==pick(PosHash.hash(d.seed(),layer,group,244),4);
    }
    private static void rail(ChunkContext c,District d,int l,int y){
        boolean east=d.east(l);
        int axis=(east?d.z():d.x())+d.railOffset(l);
        int perp=east?c.minZ():c.minX();
        if(perp>axis+23||perp+15<axis-23)return;
        ChunkWriter w=c.writer();
        int track=y+30;
        long seed=PosHash.hash(d.seed(),l,0,218);
        for(int z=c.minZ();z<=c.maxZ();z++)for(int x=c.minX();x<=c.maxX();x++){
            int v=d.across(x,z,l),a=d.along(x,z,l)-d.railOffset(l);
            if(Math.abs(a)>23||Math.abs(v)>d.half(l)*.75)continue;
            int section=Math.floorDiv(v,40),k=Math.floorMod(v,40)-22;
            boolean stop=hasStation(d,l,section),station=stop&&k>=-19&&k<=16;
            int r=Math.abs(a);
            boolean torn=!stop&&!c.layout().intact&&pick(PosHash.hash(seed,section,0,99),100)<19;
            if(r>10&&!station)continue;
            boolean pier=Math.floorMod(v,36)<3&&r>=7&&r<=9&&!d.channel(x,z,l,0);
            if(pier){
                w.fill(x,y+1,z,x,track-3,z,CONCRETE_GRAY);
                w.fill(x,track-5,z,x,track-3,z,RUST);
            }
            if(torn && Math.abs(k)<7&&r!=9)continue;
            w.fill(x,track-2,z,x,track,z,r>=9?IRON:CONCRETE_LIGHT);
            if(r<=7){
                if((v&3)==0)w.set(x,track,z,RUST);
                if((r==3||r==6)&&!torn)w.set(x,track+1,z,RAIL.setValue(BlockStateProperties.RAIL_SHAPE,east?RailShape.EAST_WEST:RailShape.NORTH_SOUTH));
            }
            if(station){
                if(r>=12&&r<=15&&k>=-16&&k<=13){
                    int stair=y+k+17;
                    w.fillAir(x,y+1,z,x,track+5,z);
                    w.fill(x,stair-2,z,x,stair-1,z,IRON);
                    w.set(x,stair,z,Blocks.POLISHED_ANDESITE_STAIRS.defaultBlockState()
                        .setValue(BlockStateProperties.HORIZONTAL_FACING,east?Direction.EAST:Direction.SOUTH));
                    w.set(x,track+10,z,Math.floorMod(k,6)==0?LIGHT:GLASS);
                    continue;
                }
                boolean post=(r==22||r==10)&&Math.floorMod(k+16,8)==0&&Math.abs(k)>3;
                if(post){
                    w.fill(x,track+1,z,x,track+11,z,CONCRETE_LIGHT);
                    if(r==22&&!d.channel(x,z,l,0))w.fill(x,y+1,z,x,track-3,z,CONCRETE_GRAY);
                }
                if(r==9)w.set(x,track,z,Blocks.YELLOW_CONCRETE.defaultBlockState());
                if(r==23&&Math.abs(k)>4){
                    w.fill(x,track+1,z,x,track+6,z,GLASS_PANE_GRAY);
                    w.set(x,track+7,z,RUST);
                }
                int roof=track+9+(23-r)/4;
                if(r>=8||Math.abs(k)<=4)w.set(x,roof,z,r%6==0?GLASS:CONCRETE_LIGHT);
                if((k&7)==0&&r>8)w.set(x,track+8,z,r==15?LIGHT:IRON);
                if(Math.abs(k)==13&&r>=13&&r<=19)w.set(x,track+1,z,SMOOTH_STONE_SLAB);
            }else if(r==10){
                w.set(x,track+1,z,StackRoads.fence(east));
                int bay=Math.floorMod(v,24);
                if(bay==0){w.fill(x,track,z,x,track+10,z,IRON);w.set(x,track+11,z,LIGHT);}
                else w.set(x,track+1+Math.min(bay,24-bay)*2/3,z,RUST);
            }else if(Math.floorMod(v,24)==0)w.set(x,track+10,z,IRON);
        }
    }
}
