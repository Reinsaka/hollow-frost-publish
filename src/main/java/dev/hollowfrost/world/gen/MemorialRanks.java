package dev.hollowfrost.world.gen;

import dev.hollowfrost.world.layout.CityFabric;
import static dev.hollowfrost.world.gen.Palette.*;
import static dev.hollowfrost.world.gen.IndustrialCity.*;

/** Aligned concrete monoliths with a recessed bronze register, low plinth,
 * votive lights and an open portico. All details stay inside a reserved lot. */
final class MemorialRanks {
    private MemorialRanks(){}
    static void paint(ChunkContext c,CityFabric f){
        var w=c.writer();int y=f.base;
        for(var p:f.memorials){
            if(!w.intersects(p.x()-27,p.z()-27,p.x()+27,p.z()+27))continue;
            for(int x=c.minX();x<=c.maxX();x++)for(int z=c.minZ();z<=c.maxZ();z++){
                int a=p.east()?x-p.x():z-p.z(),b=p.east()?z-p.z():x-p.x();
                int u=Math.abs(a),v=Math.abs(b),top=y+p.height();
                if(u>27||v>15)continue;
                w.set(x,y,z,CONCRETE_LIGHT);
                w.fillAir(x,y+1,z,x,y+6,z);
                if(u==27||v==15)continue;
                w.set(x,y+1,z,CONCRETE_GRAY);
                if(u<=24&&v<=12)w.set(x,y+2,z,CONCRETE_DARK);
                if(u<=22&&v<=10){
                    // Hollow interior, closed roof. Each rank shares its silhouette.
                    w.set(x,y+3,z,CONCRETE_GRAY);
                    if(u>=21||v>=9){
                        var stone=f.level==2?CONCRETE_WHITE:f.level==1?CONCRETE_LIGHT:CONCRETE_GRAY;
                        w.fill(x,y+4,z,x,top-1,z,stone);
                        if(v==10&&u<14){
                            w.fill(x,y+4,z,x,y+9,z,CONCRETE_DARK);
                            w.fill(x,y+5,z,x,y+8,z,u%4==0?IRON:COPPER_WEATHERED);
                            if(u==0)w.set(x,y+7,z,LIGHT);
                        }
                    }
                    w.fill(x,top,z,x,top+1,z,CONCRETE_LIGHT);
                    w.set(x,top+2,z,SNOW_BLOCK);
                }
                if(v==13&&u<=16){
                    if(u%8==0)w.fill(x,y+2,z,x,y+10,z,IRON);
                    w.set(x,y+11,z,CONCRETE_LIGHT);
                    if(u%8==4)w.set(x,y+10,z,LIGHT);
                }
                if(v==14&&u==24){
                    w.fill(x,y+2,z,x,y+4,z,CONCRETE_DARK);w.set(x,y+5,z,LIGHT);
                }
            }
        }
    }
}
