package dev.hollowfrost.world.gen;

import dev.hollowfrost.ModLootTables;
import dev.hollowfrost.world.layout.*;
import dev.hollowfrost.world.layout.WorldLayout.Lot;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import static dev.hollowfrost.world.gen.Palette.*;
import static dev.hollowfrost.world.gen.IndustrialCity.*;
import static dev.hollowfrost.world.layout.WorldLayout.pick;

/** Connected four-metre structural bays. Setbacks expose the roof of the lower wing. */
final class Terraces {
    private static final BlockState NORTH=Blocks.POLISHED_ANDESITE_STAIRS.defaultBlockState()
        .setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.NORTH);
    private static final BlockState SOUTH=NORTH.setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.SOUTH);
    private static final BlockState GLASS=Blocks.GRAY_STAINED_GLASS.defaultBlockState();
    private static final BlockState PALE=Blocks.WHITE_STAINED_GLASS.defaultBlockState();
    private static final BlockState[] BASE={CONCRETE_LIGHT,CONCRETE_GRAY,CONCRETE_DARK,CONCRETE_GRAY};
    private static final BlockState[] MID={CONCRETE_LIGHT,SMOOTH_STONE,CONCRETE_GRAY,POLISHED_ANDESITE};
    private static final BlockState[] HIGH={CONCRETE_WHITE,CALCITE,SMOOTH_STONE,CONCRETE_LIGHT};
    private static BlockState material(Lot l){
        return (l.layer()==2?HIGH:l.layer()==1?MID:BASE)[pick(l.seed()>>>9,4)];
    }
    private static int neighbour(CityFabric f,int i,int j){
        return f.owner[i]==f.owner[j]?f.roof(j):0;
    }
    static void column(ChunkWriter w,CityFabric f,int i,int x,int z){
        Lot l=f.at(i);int base=f.base,dx=x-l.x(),dz=z-l.z(),u=(x-f.x0)&3,v=(z-f.z0)&3;
        int height=f.roof(i),y=base;
        boolean core=Math.abs(dx)<=5&&dz>=-10&&dz<=3;
        boolean lobby=Math.abs(dx)<=5&&dz>=-1&&dz<=10;
        boolean post=u==0&&v==0;
        int outside=height;
        int side=0;
        if(u==0||u==3){
            outside=neighbour(f,i,i+(u==0?-1:1));if(outside<height)side=1;
        }
        if(v==0||v==3){
            int o=neighbour(f,i,i+(v==0?-f.n:f.n));
            if(o<Math.min(height,outside)){side=2;outside=o;}
        }
        int family=l.family(),phase=pick(l.seed()>>>31,8);
        int t=side==1?dz:dx;
        int module=Math.floorMod(t+phase, family%3==0?10:family%3==1?8:7);
        int recess=0;
        if(u==1||u==2){
            int r=neighbour(f,i,i+(u==1?-1:1));
            if(r<height&&Math.floorMod(dz+phase,family%3==0?10:family%3==1?8:7)>=3)recess=r+1;
        }
        if(v==1||v==2){
            int r=neighbour(f,i,i+(v==1?-f.n:f.n));
            if(r<height&&Math.floorMod(dx+phase,family%3==0?10:family%3==1?8:7)>=3)recess=r+1;
        }
        boolean rib=module<=1 || post, window=module>=3&&module<=6;
        boolean shaft=core&&Math.abs(dx)<=3&&dz>=-9&&dz<=-2;
        boolean exterior=side!=0;
        var stone=material(l);
        var trim=l.layer()==0?RUST:l.layer()==1?IRON:CONCRETE_WHITE;
        boolean hub=family==5||family==13||family==19||family==21||family==28;
        int top=f.remaining(i);
        int ruin=pick(l.seed()>>>14,10);
        int along=switch(pick(l.seed(),4)){case 0->dx;case 1->dz;case 2->-dx;default->-dz;};
        long damage=l.abandoned()?PosHash.hash(l.seed(),dx>>3,dz>>3,2211):0;
        if(top<height && !shaft && ruin<8){
            top=Math.clamp(top+pick(PosHash.hash(damage,x,z,2207),4)-2,3,height-1);
        }
        if(!shaft&&top==height&&(!l.abandoned()||ruin<8))w.sealColumn(x,y+height,z,exterior?trim:SMOOTH_STONE);
        else if(!shaft&&ruin<8&&top>=10)w.sealColumn(x,y+top/10*10,z,CONCRETE_GRAY);
        w.set(x,y,z,CONCRETE_GRAY);
        w.setAir(x,y+1,z);
        if(shaft){
            stair(w,x,base,z,dx,dz,top,l);
            return;
        }
        boolean partition=!core&&!lobby&&!exterior && Math.abs(dx)>8 && Math.abs(dz)>9 &&
            (Math.floorMod(dx+phase,20)==0&&Math.floorMod(dz,14)>5 ||
             Math.floorMod(dz,24)==0&&Math.floorMod(dx,16)>8);
        boolean access=Math.abs(dx)<4||Math.abs(dz-8)<3;
        int road=f.ways.decks[i]&255;
        for(int b=0;b<top;b+=10){
            int Y=y+b;
            boolean face=exterior&&b>=outside;
            boolean torn=top<height && b+10>=top;
            if(b!=0)w.set(x,Y,z,torn?CONCRETE_GRAY:face?trim:POLISHED_ANDESITE);
            if(l.abandoned()&&ruin>=8){
                // Slumped wings settle on rubble. Keep jagged shear walls at
                // the old partitions instead of repeating exposed beam grids.
                long fracture=PosHash.hash(damage,x,z,3);
                int pile=Math.clamp(1+along/9+pick(damage,4)+pick(fracture,3),1,top);
                if((face&&!window||partition)&&pick(fracture>>>9,6)!=0)
                    pile=Math.max(pile,top-pick(fracture>>>15,4));
                if(pile>1)w.fill(x,y+1,z,x,y+pile-1,z,CONCRETE_GRAY);
                w.set(x,y+pile,z,pick(damage>>>8,4)==0?trim:pick(fracture>>>20,3)==0?stone:CONCRETE_GRAY);
                break;
            }
            int band=CityFabricLevel.of(b);
            boolean corridor=band>=0&&(road&(1<<band))!=0;
            int limit=Math.min(b+9,top);
            if(torn){
                if((face&&!window)||partition || post&&!access&&((dx+dz)&7)==0){
                    int broken=limit-pick(PosHash.hash(damage,x,z,2136),3);
                    if(broken>b)w.fill(x,Y+1,z,x,y+broken,z,face?stone:trim);
                }else if(!core&&!lobby&&!access&&limit>b&&pick(PosHash.hash(damage,x,z,2137),7)==0)
                    w.set(x,Y+1,z,CONCRETE_GRAY);
                continue;
            }
            if(corridor)continue;
            if(family==CityFabric.LIBRARY){
                GrandLibrary.floor(w,x,Y,z,dx,dz,b,face,module,lobby,access);
                continue;
            }
            if(face&&!lobby&&family>=29){
                CivicWorks.facade(w,x,Y,z,t,phase,family,b,stone);
                if(b==0&&access)w.fillAir(x,Y+1,z,x,Y+6,z);
            }else if(face&&!lobby){
                int sill=hub?2:family%4==0?4:3,head=family%3==1?7:6;
                boolean cornice=family%4==2&&b%40==30;
                boolean grille=family%4==3&&module==4;
                if(rib||!window||cornice||grille){
                    w.fill(x,Y+1,z,x,y+limit,z,grille?IRON_BARS:cornice?CONCRETE_LIGHT:rib?trim:stone);
                }else{
                    w.fill(x,Y+1,z,x,Y+sill-1,z,stone);
                    if(module==6||hub&&b%30==0)w.fill(x,Y+sill,z,x,Y+head,z,GLASS);
                    w.fill(x,Y+head+1,z,x,Y+9,z,stone);
                }
                if((b%30==0||family%5==2)&&!rib)w.set(x,Y+1,z,trim);
                if(module==2&&b%40==10&&((x+z)&3)==0)w.set(x,Y+7,z,LIGHT);
                if(b==0&&access)w.fillAir(x,Y+1,z,x,Y+6,z);
            }else if(!core&&!lobby&&!access){
                if(recess!=0&&b>=recess-1){
                    w.fill(x,Y+1,z,x,Y+8,z,l.layer()==2?PALE:GLASS);
                }else if(post&&(dx&15)<4&&(dz&15)<4){
                    w.fill(x,Y+1,z,x,y+limit,z,trim);
                }else if(partition){
                    w.fill(x,Y+1,z,x,Y+(hub?8:6),z,stone);
                    if(hub)w.set(x,Y+5,z,GLASS);
                }
                if(hub && ((dx&15)==0||(dz&15)==0) && b+9<top)w.set(x,Y+9,z,trim);
            }
            if(dx==4&&dz==-5)w.set(x,Y+7,z,LIGHT);
            // Calibrated on surviving floor area after the four-level street cut.
            if(!corridor&&!core&&!lobby&&!face&&!access&&!post&&!partition&&
                u==2&&v==2&&b+9<top&&pick(PosHash.hash(l.seed(),x,z,b,2940),10000)<518){
                w.chest(x,Y+1,z,Direction.NORTH,family<3?ModLootTables.CITY_SUPPLY:ModLootTables.INDUSTRIAL_SUPPLY,
                    PosHash.hash(l.seed(),x,z,b,2941));
            }
        }
        if(top==height){
            if(family==CityFabric.LIBRARY && height==l.height() && Math.abs(dx)<=11 && Math.abs(dz)<=11){
                GrandLibrary.lantern(w,x,y+height,z,dx,dz);
                return;
            }
            if(family>=29 && height==l.height() && Math.abs(dx)<=11 && Math.abs(dz)<=11){
                CivicWorks.crown(w,x,y+height,z,dx,dz,family);
                return;
            }
            if(exterior&&rib)w.fill(x,y+height+1,z,x,y+height+(hub?4:2),z,trim);
            if(!exterior&&Math.abs(dx+7)<=2&&Math.abs(dz+6)<=3){
                int cap=family%4+2;
                w.fill(x,y+height+1,z,x,y+height+cap,z,trim);
                w.set(x,y+height+cap+1,z,IRON_BARS);
            }else if(!exterior&&((x*31+z)&7)!=0)w.snowLayer(x,y+height+1,z,1);
        }
    }
    // Twin flights meet on a three-block landing. All floor portals are on the south side.
    private static void stair(ChunkWriter w,int x,int y,int z,int dx,int dz,int top,Lot l){
        for(int b=0;b<top;b+=10){
            int k=-dz-1;
            int step=k>=6?5:dx<0?k:11-k;
            if(dx==0&&k<6){
                w.fill(x,y+b+1,z,x,y+Math.min(b+9,top),z,IRON);
                if(k==4)w.set(x,y+b+6,z,LIGHT);
                continue;
            }
            if(b+step>top)break;
            if(l.abandoned() && pick(PosHash.hash(l.seed(),b/10,dx+dz,2340),9)<2)continue;
            w.set(x,y+b+step,z,k>=6?SMOOTH_STONE:dx<0?NORTH:SOUTH);
        }
    }
    static final class CityFabricLevel {
        static int of(int b){return switch(b){case 0->0;case 30->1;case 60->2;case 100->3;default->-1;};}
    }
}
