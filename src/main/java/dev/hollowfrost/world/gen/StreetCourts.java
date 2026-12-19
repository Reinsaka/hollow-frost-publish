package dev.hollowfrost.world.gen;

import dev.hollowfrost.world.layout.CityFabric;
import static dev.hollowfrost.world.gen.Palette.*;
import static dev.hollowfrost.world.gen.IndustrialCity.*;

/** Open-air public works. No ticking blocks, block entities or cross-chunk writes. */
final class StreetCourts {
    private StreetCourts(){}
    static void paint(ChunkContext c,CityFabric f){
        var w=c.writer();
        int y=f.base;
        for(var q:f.courts){
            if(!w.intersects(q.x()-8,q.z()-8,q.x()+8,q.z()+8))continue;
            for(int x=c.minX();x<=c.maxX();x++)for(int z=c.minZ();z<=c.maxZ();z++){
                int a=q.east()?x-q.x():z-q.z(), b=q.east()?z-q.z():x-q.x();
                int u=Math.abs(a),v=Math.abs(b);
                if(u>8||v>8)continue;
                w.set(x,y,z,u==8||v==8?CONCRETE_LIGHT:v<=1?SMOOTH_STONE:CONCRETE_GRAY);
                w.fillAir(x,y+1,z,x,y+6,z);
                switch(q.kind()){
                    case 0 -> { // resonator pipes suspended in a pair of rusted frames
                        if(u==7&&v==5)w.fill(x,y+1,z,x,y+19,z,IRON);
                        if(u<=7&&v==5){
                            w.fill(x,y+17,z,x,y+18,z,RUST);
                            if((a&1)==0){
                                int h=2+Math.floorMod(a*5+b,9);
                                w.fill(x,y+h,z,x,y+15,z,COPPER_WEATHERED);
                                w.set(x,y+h,z,IRON);
                                w.set(x,y+16,z,CHAIN);
                                w.set(x,y,z,IRON);
                            }
                        }
                        if(u==7&&v<5)w.set(x,y+18,z,v==0?LIGHT:IRON);
                    }
                    case 1 -> { // transverse frames and a continuous glazed lantern
                        if(v>5)break;
                        if(u%4==0){
                            if(v==5)w.fill(x,y+1,z,x,y+10,z,CONCRETE_LIGHT);
                            w.set(x,y+10,z,v==0?LIGHT:IRON);
                        }
                        w.set(x,y+11,z,v<=2?TINTED_GLASS:CONCRETE_WHITE);
                        if(v==4&&u%4!=0)w.set(x,y+1,z,SMOOTH_STONE_SLAB);
                    }
                }
            }
        }
    }
}
