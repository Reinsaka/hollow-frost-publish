package dev.hollowfrost.world.layout;

import java.util.*;
import static dev.hollowfrost.world.layout.WorldLayout.*;

/** A cheap extension of the city street frame, also available outside CityPlan bounds. */
public record Approach(int x,int z,double dx,double dz,int length,long key) {
    public int wx(double t){return x+(int)Math.round(t*dx);}
    public int wz(double t){return z+(int)Math.round(t*dz);}
    public double along(int a,int b){return (a-x)*dx+(b-z)*dz;}
    public double cross(int a,int b){return (b-z)*dx-(a-x)*dz;}
    public static final int START=-64;
    static List<Approach> plan(District d,int l){
        var list=new ArrayList<Approach>();
        boolean memorial=d.style(l)==MEMORIAL;
        double angle=memorial?0:avenueAngle(d,l);
        for(int side=0;side<4;side++){
            long key=PosHash.hash(d.seed(),l,side,3004);
            trial:for(int turn=0;turn<43;turn++){
                double a=angle+side*Math.PI/2+((turn+1)/2)*(turn%2==1?1:-1)*.033;
                double u=Math.cos(a),v=Math.sin(a);
                int r=(int)d.edge((int)(1000*u),(int)(1000*v),l);
                int x=d.x()+(int)Math.round(u*r),z=d.z()+(int)Math.round(v*r);
                var road=new Approach(x,z,u,v,244+pick(key,48),key);
                for(int t=START;t<=road.length+8;t+=8){
                    int px=road.wx(t),pz=road.wz(t);
                    if(Math.hypot(px,pz)<threshold(l)+16||d.channel(px,pz,l,20)||d.rail(px,pz,l,13))continue trial;
                    for(var p:d.lifts())if(p.touches(px,pz,55))continue trial;
                }
                list.add(road);break;
            }
        }
        return List.copyOf(list);
    }
}
