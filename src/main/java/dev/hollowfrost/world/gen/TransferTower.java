package dev.hollowfrost.world.gen;

import dev.hollowfrost.world.layout.WorldLayout.Lift;
import dev.hollowfrost.world.layout.StairWear;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import static dev.hollowfrost.world.gen.Palette.*;
import static dev.hollowfrost.world.gen.IndustrialCity.*;

/** Circular shell. Four bent landings join tangential stair flights on each turn. */
final class TransferTower {
    private static final Direction[] UP={Direction.EAST,Direction.SOUTH,Direction.WEST,Direction.NORTH};
    private static final BlockState[] STEPS=new BlockState[4];
    static {
        for(int i=0;i<4;i++)STEPS[i]=Blocks.POLISHED_ANDESITE_STAIRS.defaultBlockState()
            .setValue(BlockStateProperties.HORIZONTAL_FACING,UP[i]);
    }

    static void build(ChunkContext c,Lift p,int low,int high) {
        var w=c.writer();
        long seed=c.layout().seed();
        var damage=StairWear.tower(p,seed,high-low);
        int last=((high-low-1)/15)%4, end=(high-low-1)%15-7;
        for(int x=c.minX();x<=c.maxX();x++)for(int z=c.minZ();z<=c.maxZ();z++){
            int a=x-p.x(),b=z-p.z(),r=a*a+b*b;
            if(r>1600)continue;
            int lateral=Math.min(Math.abs(a),Math.abs(b));
            if(r>=37*37){
                int rib=(int)Math.round(Math.atan2(b,a)*160/Math.PI);
                // City1/City2: long cast panels, paired risers, a belled foot and
                // a compressed collar under the deck. Only touch the old 37..40 shell.
                int panel=Math.floorMod(rib,40);
                boolean jacket=r<39*39;
                boolean pipe=Math.abs(panel-11)<=1||Math.abs(panel-16)<=1;
                boolean ribbed=panel==6||panel==21||panel==33;
                var shell=p.layer()==0?CONCRETE_GRAY:CONCRETE_LIGHT;
                if(jacket||pipe||ribbed){
                    var skin=pipe?(panel<=12?COPPER_WEATHERED:RUST):
                        ribbed?IRON:panel==25?CONCRETE_DARK:shell;
                    w.fill(x,low,z,x,high-1,z,skin);
                    if(lateral<=5)for(int h=low+16;h<high-48;h+=30)
                        w.fillAir(x,h,z,x,h+13,z);
                }
                if(!jacket&&!pipe&&!ribbed){
                    w.fill(x,low,z,x,low+12,z,shell);
                    w.fill(x,high-32,z,x,high-1,z,shell);
                }
                for(int h=low+11;h<high-34;h+=60){
                    w.fill(x,h,z,x,h+1,z,pipe?RUST:IRON);
                    if(!jacket&&!pipe&&!ribbed)w.snowLayer(x,h+2,z,2);
                    if(r>38*38 && panel==28)w.set(x,h+1,z,LIGHT);
                    if(pipe)w.set(x,h+22,z,IRON);
                }
                w.fill(x,high-34,z,x,high-32,z,IRON);
                if(jacket && panel>=8&&panel<=20)w.set(x,low+14,z,pipe?IRON:COPPER_WEATHERED);
                if(lateral<=5){
                    w.set(x,low,z,CONCRETE_LIGHT);
                    w.fillAir(x,low+1,z,x,low+9,z);
                    if(lateral==4)w.set(x,low+10,z,LIGHT);
                }
                if(lateral==0 && r==37*37){
                    int q=b<0?0:a>0?1:b>0?2:3;
                    for(int h=low+q*15+11;h<high;h+=60){
                        w.fill(x,h-1,z,x,h+1,z,IRON);
                        w.set(x,h,z,LIGHT);
                    }
                }
                continue;
            }
            w.set(x,low,z,r<17*17?CONCRETE_LIGHT:CONCRETE_GRAY);
            w.fillAir(x,low+1,z,x,high-1,z);
            w.fillAir(x,high+1,z,x,high+4,z);
            w.set(x,high,z,r>32*32?IRON:r>31*31?COPPER_WEATHERED:lateral<3?CONCRETE_LIGHT:CONCRETE_GRAY);
            if(r>25*25 && r<26*26 && lateral>=4 && lateral<=10){
                w.fill(x,high+1,z,x,high+2,z,IRON_BARS);
                if(lateral==10)w.set(x,high+2,z,LIGHT);
            }

            if(r<26*26){
                if(Math.abs(a)==13 && Math.abs(b)>=8 && Math.abs(b)<=10){
                    w.fill(x,low+1,z,x,high-1,z,Math.abs(b)==9?COPPER_WEATHERED:IRON);
                    for(int h=low+4;h<high;h+=15)w.set(x,h,z,Math.abs(b)==9?LIGHT:RUST);
                }
                continue;
            }
            // Each straight run occupies the central 15 columns. At a bend both
            // neighbouring projections clamp to the exact same landing elevation.
            int q=Math.abs(b)>=Math.abs(a)?(b<0?0:2):(a>0?1:3);
            int tangent=switch(q){case 0->a;case 1->b;case 2->-a;default->-b;};
            int step=Math.clamp(tangent+8,0,15), phase=q*15+step;
            boolean flight=Math.abs(tangent)<=7;
            for(int dy=phase;dy<=high-low;dy+=60){
                if(dy==0)continue;
                int h=low+dy;
                // Open the final flight for its full length. A raised truss and
                // two side rails frame it at street level, never a slab at head height.
                if(h<high && (dy>high-low-5 || q==last && flight && dy>high-low-15))
                    w.fillAir(x,high,z,x,high+3,z);
                int stripe=Math.max(Math.abs(a),Math.abs(b))-27;
                int hit=damage.at(dy,stripe);
                if(!flight && hit>0 && damage.at(Math.min(high-low,dy+1),stripe)!=2)hit=1;
                if(hit==2){
                    if(r<27*27 && (seed+dy)%3==0)w.set(x,h-2,z,RUST);
                    continue;
                }
                if(h>low+1)w.set(x,h-1,z,r<27*27?RUST:CONCRETE_DARK);
                if(h>low+2 && r<27*27)w.set(x,h-2,z,IRON);
                w.set(x,h,z,hit==1?(flight?Blocks.COBBLESTONE_STAIRS.defaultBlockState()
                    .setValue(BlockStateProperties.HORIZONTAL_FACING,UP[q]):CONCRETE_GRAY)
                    :flight?STEPS[q]:r<27*27?IRON:CONCRETE_LIGHT);
                if(h<high-4 && r<27*27 && hit==0){
                    w.set(x,h+1,z,IRON_BARS);
                    if(tangent==0 || Math.abs(a)==Math.abs(b)){
                        w.set(x,h-1,z,LIGHT);
                        w.set(x,h+1,z,LIGHT);
                    }
                }
                if(!flight && Math.abs(a)==Math.abs(b) && Math.abs(a)==20)
                    w.set(x,h,z,LIGHT);
            }
        }
        portal(w,p,high,last,end);
    }
    private static void portal(ChunkWriter w,Lift p,int y,int side,int end){
        var f=UP[side];var out=f.getCounterClockWise();
        int x=p.x(),z=p.z();
        for(int t=-9;t<=end+6;t++)for(int radius=23;radius<=38;radius++){
            int a=x+radius*out.getStepX()+t*f.getStepX();
            int b=z+radius*out.getStepZ()+t*f.getStepZ();
            if(!w.contains(a,b))continue;
            boolean post=t==-9||t==end+5||t==-2;
            boolean curb=radius==25||radius==37;
            // Keep the landing level and flush with the last tread.
            if(t>end && radius>=26 && radius<=36){
                w.fillAir(a,y+1,b,a,y+6,b);
                w.set(a,y,b,t==end+1||radius==26||radius==36?RUST:CONCRETE_LIGHT);
            }
            if(t<end && t>=-8 && (curb || t==-8 && radius>25 && radius<37)){
                boolean eastWest=(curb?f:out).getAxis()==Direction.Axis.X;
                w.set(a,y+1,b,eastWest?IRON_BARS.setValue(BlockStateProperties.EAST,true)
                    .setValue(BlockStateProperties.WEST,true):IRON_BARS.setValue(BlockStateProperties.NORTH,true)
                    .setValue(BlockStateProperties.SOUTH,true));
                if((radius+t)%5==0)w.set(a,y+2,b,LIGHT);
            }
            if(curb && post){
                w.fill(a,y+1,b,a,y+6,b,IRON);
                w.set(a,y+4,b,LIGHT);
            }
            int roof=y+7+Math.max(0,2-Math.abs(radius-31)/3);
            if(post && radius>=25&&radius<=37)w.fill(a,y+6,b,a,roof,b,RUST);
            if(radius>=24)w.set(a,roof,b,post||curb||radius%3==0?IRON:TINTED_GLASS);
            if((t==end+5||t==-9) && (radius==26||radius==36))w.set(a,y+5,b,LIGHT);
        }
    }
}
