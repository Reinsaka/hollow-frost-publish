package dev.hollowfrost.world.gen;

import dev.hollowfrost.ModLootTables;
import dev.hollowfrost.world.layout.PosHash;
import dev.hollowfrost.world.layout.WorldLayout.Lot;
import java.util.BitSet;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import static dev.hollowfrost.world.gen.IndustrialCity.*;

/** Record only this building's surviving blocks in this chunk. Empty overhangs receive no floating shelves. */
final class BuildingSupplies {
    private final ChunkWriter w;
    private final int floor, height;
    private final BitSet occupied;
    private static final Direction[] FACE={Direction.NORTH,Direction.SOUTH,Direction.EAST,Direction.WEST};

    BuildingSupplies(ChunkWriter writer,int base,int limit) {
        w=writer;
        floor=base;
        height=limit;
        occupied=new BitSet(Math.min(limit,64)*256);
    }
    void record(int x,int y,int z,BlockState state){
        int h=y-floor-1;
        if(h>=0 && h<height)occupied.set((h<<8)|(z&15)<<4|(x&15),!state.isAir());
    }
    void scatter(Lot l) {
        int mx=w.chunk().getPos().getMinBlockX(),mz=w.chunk().getPos().getMinBlockZ();
        int slots=(occupied.length()+2559)/2560;
        int[] available=new int[slots];
        int count=0;
        for(int k=0;k<slots;k++){
            int start=occupied.nextSetBit(k*2560);
            if(start>=0 && start<(k+1)*2560)available[count++]=k;
        }
        // Stochastic rounding preserves the old column's expected budget / 2.5.
        // Sample without replacement in compressed coordinates, then insert a
        // mandatory gap between selected storeys whenever the footprint allows.
        var rng=new dev.hollowfrost.world.layout.WorldLayout.Rng(PosHash.hash(l.seed(),mx,mz,762));
        int wanted=Math.min(count,(slots*2+rng.nextInt(5))/5);
        int gap=wanted*2<=count+1?1:0;
        int space=count-gap*(wanted-1),chosen=0;
        for(int slot=0;slot<space && chosen<wanted;slot++){
            if(rng.nextInt(space-slot)>=wanted-chosen)continue;
            int band=available[slot+gap*chosen++]*10;
            int end=Math.min(height,band+10)<<8;
            int start=occupied.nextSetBit(band<<8);
            int y=floor+band+1;
            long seed=PosHash.hash(l.seed(),mx,band,mz,704);
            int best=Integer.MIN_VALUE,bx=0,bz=0;
            Direction look=Direction.NORTH;
            // Prefer a real floor with two clear blocks, sometimes choose a wall recess.
            boolean inset=(seed&3)==0;
            for(int i=0;i<256;i++){
                int u=(int)(seed+97*i)&255;
                int x=mx+(u&15),z=mz+(u>>4);
                if((u&15)==0||(u&15)==15||(u>>4)==0||(u>>4)==15)continue;
                int a=x-l.x(),c=z-l.z();
                if(Math.abs(a)>26||Math.abs(c)>24||Math.abs(a)<=4)continue;
                if(c>=-14 && c<=-2 && l.family()==6 &&
                   (Math.abs(Math.abs(a)-14)<=5 || (band==20 && c<=-10)))continue;
                int support=-1;
                for(int h=0;h<=10 && y+h<=floor+height;h++)
                    if(!w.get(x,y+h-1,z).isAir()){support=h;break;}
                boolean open=w.get(x,y,z).isAir() && w.get(x,y+1,z).isAir();
                int score=(support==0?8:support>0?2:0)+(open!=inset?2:0);
                Direction facing=FACE[(int)(seed>>>9)&3];
                for(int k=0;k<4;k++){
                    var d=FACE[(((int)(seed>>>8))+k)&3];
                    int fx=x+d.getStepX(),fz=z+d.getStepZ();
                    if(w.get(fx,y,fz).isAir() && w.get(fx,y+1,fz).isAir() && !w.get(fx,y-1,fz).isAir()){
                        score+=5;facing=d;break;
                    }
                }
                if(score>best){best=score;bx=x;bz=z;look=facing;}
                if(best==15)break;
            }
            if((l.abandoned() || l.family()>=21) && best<13)continue;
            if(l.family()>=21 && Math.abs(bz-l.z()-3)<5 && band==20)continue;
            if(best==Integer.MIN_VALUE){
                bx=mx+8;bz=mz+8;look=Direction.SOUTH;
            }
            int fx=bx+look.getStepX(),fz=bz+look.getStepZ();
            if(w.get(bx,y-1,bz).isAir()){
                // Tie an elevated locker shelf to the closest surviving beam in this band.
                int anchor=start,dist=100;
                for(int k=start;k>=0 && k<end;k=occupied.nextSetBit(k+1)){
                    int d=Math.abs(mx+(k&15)-bx)+Math.abs(mz+((k>>4)&15)-bz)+((k>>8)-band);
                    if(d<dist){anchor=k;dist=d;}
                }
                int ax=mx+(anchor&15),az=mz+((anchor>>4)&15);
                for(int h=y-1;h<floor+1+(anchor>>8);h++)if(w.get(ax,h,az).isAir())w.set(ax,h,az,RUST);
                w.fill(ax,y-1,az,bx,y-1,az,IRON);
                w.fill(bx,y-1,bz,bx,y-1,az,IRON);
            }
            w.setAir(bx,y+1,bz);
            w.fillAir(fx,y,fz,fx,y+1,fz);
            if(w.get(fx,y-1,fz).isAir())w.set(fx,y-1,fz,IRON);
            w.chest(bx,y,bz,look,l.family()>=3?ModLootTables.INDUSTRIAL_SUPPLY:ModLootTables.CITY_SUPPLY,seed);
        }
    }
}
