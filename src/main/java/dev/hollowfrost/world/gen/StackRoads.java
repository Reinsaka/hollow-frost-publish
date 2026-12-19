package dev.hollowfrost.world.gen;

import dev.hollowfrost.world.layout.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;
import static dev.hollowfrost.world.gen.Palette.*;
import static dev.hollowfrost.world.gen.IndustrialCity.*;
import static dev.hollowfrost.world.layout.CityFabric.DECK;
import static dev.hollowfrost.world.layout.WorldLayout.pick;

/** Layer-relative decks. The roads also cut public passages through intersected podiums. */
final class StackRoads {
    private StackRoads(){}
    // Chunk generation does not trigger neighbour updates. Explicitly connect
    // wall segments, including both arms of a corner, across chunk boundaries.
    private static final BlockState[] WALL=new BlockState[16];
    static {
        for(int i=0;i<16;i++)WALL[i]=Blocks.POLISHED_BLACKSTONE_WALL.defaultBlockState()
            .setValue(BlockStateProperties.NORTH_WALL,(i&1)!=0?WallSide.LOW:WallSide.NONE)
            .setValue(BlockStateProperties.EAST_WALL,(i&2)!=0?WallSide.LOW:WallSide.NONE)
            .setValue(BlockStateProperties.SOUTH_WALL,(i&4)!=0?WallSide.LOW:WallSide.NONE)
            .setValue(BlockStateProperties.WEST_WALL,(i&8)!=0?WallSide.LOW:WallSide.NONE)
            .setValue(BlockStateProperties.UP,i!=5&&i!=10);
    }
    static BlockState fence(boolean alongX){return WALL[alongX?10:5];}
    static void paint(ChunkContext c,CityFabric f){
        var w=c.writer();int base=f.base;
        for(int z=c.minZ();z<=c.maxZ();z++)for(int x=c.minX();x<=c.maxX();x++){
            int i=f.index(x,z);
            if(f.owner[i]!=0){
                Terraces.column(w,f,i,x,z);
                if(f.ways.decks[i]==0){w.endColumn();continue;}
            }
            int mask=f.ways.decks[i]&255;
            if(mask==0)continue;
            int a=(x-f.x0)&3,b=(z-f.z0)&3;
            int edge=0;
            if(a==0||a==3)edge|=mask&~f.ways.decks[i+(a==0?-1:1)];
            if(b==0||b==3)edge|=mask&~f.ways.decks[i+(b==0?-f.n:f.n)];
            boolean lowerRoad=false;
            for(int j=0;j<DECK.length;j++){
                int bit=1<<j;if((mask&bit)==0)continue;
                int h=DECK[j],y=base+h;
                boolean curb=(edge&bit)!=0;
                boolean building=f.remaining(i)>h&&f.owner[i]!=0;
                if(!f.ways.open(i,j)){
                    if(!building&&curb&&a==0&&b==0)w.fill(x,y-5,z,x,y-2,z,IRON_BARS);
                    continue;
                }
                int phase=Math.floorMod(x+z+f.level*11,32);
                int rails=0;
                if(curb){
                    if(a==0&&(f.ways.decks[i-1]&bit)==0||a==3&&(f.ways.decks[i+1]&bit)==0)rails|=5;
                    if(b==0&&(f.ways.decks[i-f.n]&bit)==0||b==3&&(f.ways.decks[i+f.n]&bit)==0)rails|=10;
                }
                if(j>0){
                    w.set(x,y-1,z,curb?RUST:j>1?CONCRETE_GRAY:IRON);
                    if(!building&&curb&&phase<6)w.set(x,y-2,z,IRON);
                    if(!building&&!lowerRoad&&f.roof(i)==0&&a==0&&b==0&&curb&&
                        pick(PosHash.hash(f.salt,f.x(i),f.z(i),100+j),26)==0&&
                        !f.d.channel(x,z,f.level,0)&&!f.d.rail(x,z,f.level,0)&&f.plan.pitDistance(x,z)>5){
                        w.fill(x,base+1,z,x,y-2,z,CONCRETE_LIGHT);
                        w.set(x,y-3,z,RUST);
                    }
                }
                boolean outside=!building&&j>0;
                boolean straightX=(f.ways.axes[i-1]&f.ways.axes[i+1]&bit)!=0;
                boolean straightZ=(f.ways.axes[i-f.n]&f.ways.axes[i+f.n]&bit)!=0;
                boolean stripe=j>0 && ((f.ways.axes[i]&bit)!=0) && (straightX&&!straightZ?b==2&&(x&7)<4:
                    straightZ&&!straightX&&a==2&&(z&7)<4);
                w.set(x,y,z,curb?CONCRETE_LIGHT:stripe?SMOOTH_STONE:CONCRETE_DARK);
                if(j==0||f.owner[i]!=0||j==1&&f.d.rail(x,z,f.level,0))w.fillAir(x,y+1,z,x,y+6,z);
                if(outside&&curb&&!(j==1&&f.d.rail(x,z,f.level,0))){
                    w.set(x,y+1,z,WALL[rails]);
                    if(phase==0){
                        w.fill(x,y+1,z,x,y+4,z,IRON);
                        w.set(x,y+5,z,LIGHT);
                    }
                }
                lowerRoad=true;
            }
            w.endColumn();
        }
        for(var q:f.exchanges)if(w.intersects(q.x()-40,q.z()-40,q.x()+40,q.z()+40))exchange(c,f,q);
    }

    /** Fold a pair of 40-block inclines around a pier. Each terminus fans out into a common plaza. */
    private static void exchange(ChunkContext c,CityFabric f,CityFabric.Exchange q){
        var w=c.writer();
        for(int z=c.minZ();z<=c.maxZ();z++)for(int x=c.minX();x<=c.maxX();x++){
            int u=q.along(x,z),v=q.cross(x,z);
            if(u< -38||u>34||Math.abs(v)>12)continue;
            boolean edge=Math.abs(v)==12;
            for(int j=0;j<DECK.length;j++){
                int y=f.base+DECK[j];
                if(u<=-21){
                    w.set(x,y,z,edge?IRON:CONCRETE_DARK);
                    if(j>0)w.set(x,y-1,z,IRON);
                    w.fillAir(x,y+1,z,x,y+6,z);
                    if((edge||u==-38)&&(f.ways.decks[f.index(x,z)]&(1<<j))==0)
                        w.set(x,y+1,z,edge&&u==-38?WALL[15]:fence(edge==q.east()));
                    if(u==-24&&Math.abs(v)==10){
                        if(j+1<DECK.length)w.fill(x,y+1,z,x,f.base+DECK[j+1]-1,z,CONCRETE_LIGHT);
                        w.set(x,y+5,z,LIGHT);
                    }
                    continue;
                }
                if(j+1==DECK.length)break;
                int r=DECK[j+1]-DECK[j],step=Math.clamp(u+21,0,40)*r/80;
                if(u<20&&Math.abs(v)<2){
                    if((u+20)%18==0)w.fill(x,y,z,x,y+r,z,CONCRETE_GRAY);
                    if(Math.abs(v)==1)w.set(x,y+step,z,RUST);
                    continue;
                }
                int road=y+(u>=20?r/2:v<0?step:r-step);
                if(u<20&&step==0&&v>0)road=y+r;
                if(u>=20&&u<=24&&Math.abs(v)>=10&&j==0)w.fill(x,y,z,x,road-1,z,CONCRETE_GRAY);
                if(u>=20&&u<=24&&Math.abs(v)>=10&&j+2<DECK.length)w.fill(x,road+1,z,x,road+(DECK[j+2]-DECK[j])/2-1,z,CONCRETE_GRAY);
                w.set(x,road-1,z,IRON);
                boolean climbs=u<20 && (v<0 ? step>(u+20)*r/80 : step<(u+22)*r/80);
                if(climbs){
                    var dir=q.east()?net.minecraft.core.Direction.EAST:net.minecraft.core.Direction.SOUTH;
                    w.set(x,road,z,Blocks.POLISHED_ANDESITE_STAIRS.defaultBlockState()
                        .setValue(BlockStateProperties.HORIZONTAL_FACING,v<0?dir:dir.getOpposite()));
                }else w.set(x,road,z,Math.abs(v)==6&&u<20&&((u+21)&7)<4?CONCRETE_WHITE:CONCRETE_DARK);
                w.fillAir(x,road+1,z,x,road+5,z);
                if(edge||u==34||u<20&&Math.abs(v)==2)
                    w.set(x,road+1,z,edge&&u==34?WALL[15]:fence((u!=34)==q.east()));
                if(edge&&(u+20)%16==0){w.fill(x,road+1,z,x,road+4,z,IRON);w.set(x,road+5,z,LIGHT);}
            }
        }
    }
}
