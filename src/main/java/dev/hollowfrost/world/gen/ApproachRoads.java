package dev.hollowfrost.world.gen;

import dev.hollowfrost.world.layout.*;
import dev.hollowfrost.world.layout.WorldLayout.District;
import static dev.hollowfrost.world.gen.Palette.*;
import static dev.hollowfrost.world.gen.IndustrialCity.*;
import static dev.hollowfrost.world.layout.WorldLayout.pick;

/** The inner end is a stop in the pedestrian graph. The outer end loses
 * shoulders, stripes, and then whole runs of pavement to the snow. */
final class ApproachRoads {
    private ApproachRoads(){}
    static void paint(ChunkContext c,District d,int l){
        if(d.half(l)==0)return;
        var m=c.layout();var w=c.writer();
        int cx=c.minX()+8,cz=c.minZ()+8,base=m.settings().y(l);
        double radius=Math.hypot(cx-d.x(),cz-d.z());
        if(radius<.82*d.half(l)-85 || radius>d.half(l)+310)return;
        for(var road:m.exits(d,l)){
            double mid=road.along(cx,cz);
            if(mid<Approach.START-13||mid>road.length()+13||Math.abs(road.cross(cx,cz))>21)continue;
            for(int x=c.minX();x<=c.maxX();x++)for(int z=c.minZ();z<=c.maxZ();z++){
                int t=(int)Math.round(road.along(x,z));
                double v=Math.abs(road.cross(x,z));
                if(t<Approach.START||t>road.length()||v>7.5)continue;
                int fade=Math.max(0,(t-60)*100/(road.length()-60));
                long key=PosHash.hash(road.key(),t>>3,0,3020);
                int wear=pick(PosHash.hash(road.key(),x>>1,z>>1,3021),100);
                if(fade>0&&(pick(key,100)<fade*fade/113||wear<fade/3||v>7.5-fade*.039))continue;
                int ground=l==0?c.sample(x,z).groundY():base+m.relief(x,z,l,d);
                int y=base;
                if(t>16){
                    // Interpolate between centreline samples. Adjacent road grades
                    // cannot differ by more than one even on a transverse slope.
                    int a=(t-16)/24*24+16,b=a+24;
                    int lo=a==16?0:m.relief(road.wx(a),road.wz(a),l,d);
                    int hi=m.relief(road.wx(b),road.wz(b),l,d);
                    y+=lo+Math.round((hi-lo)*(t-a)/24f);
                }
                if(ground>=y)w.fillAir(x,y+1,z,x,ground+3,z);
                if(ground<=y)w.fill(x,ground-1,z,x,y-1,z,CONCRETE_GRAY);
                boolean curb=v>=6.5;
                var surface=curb?CONCRETE_LIGHT:v<.75&&Math.floorMod(t,12)<6&&fade<56?SMOOTH_STONE:
                    wear<fade/2?CONCRETE_GRAY:CONCRETE_DARK;
                w.set(x,y,z,surface);
                if(curb&&t>16&&t%32==0&&fade<58){
                    w.fill(x,y+1,z,x,y+3,z,IRON);w.set(x,y+4,z,LIGHT);
                }else if(fade>15&&wear>100-fade/3)w.snowLayer(x,y+1,z,1+wear%3);
            }
        }
    }
}
