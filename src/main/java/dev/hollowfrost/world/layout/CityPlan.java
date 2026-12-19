package dev.hollowfrost.world.layout;

import java.util.*;
import static dev.hollowfrost.world.layout.WorldLayout.*;

/** All coordinates are world-space. Only the builder mutates a plan, before publication. */
public final class CityPlan {
    public record Point(int x,int z){}
    public record Passage(Point a,Point b,int width){
        public double distance(int x,int z){
            double dx=b.x-a.x,dz=b.z-a.z;
            double t=Math.clamp(((x-a.x)*dx+(z-a.z)*dz)/Math.max(1,dx*dx+dz*dz),0,1);
            double u=x-a.x-t*dx,v=z-a.z-t*dz;
            return Math.sqrt(u*u+v*v);
        }
    }
    public record Room(int x,int z,int kind,int size,long key){}
    public record Breach(int x,int z,int length,int radius,double cos,double sin,double phase){
        public double distance(int px,int pz){
            int a=px-x,b=pz-z;
            if(Math.abs(a)>length+35||Math.abs(b)>length+35)return 1000;
            double u=a*cos+b*sin,v=b*cos-a*sin;
            double s=u/length,t=(v+radius*.20*Math.sin(s*4+phase))/radius;
            return (Math.sqrt(s*s+t*t)-.91-.058*Math.cos(t*4+phase)-.055*Math.sin(6*s-phase))*radius;
        }
    }
    public static final class Network {
        public final List<Passage> lines=new ArrayList<>();
        private final Map<Integer,List<Passage>> bins=new HashMap<>();
        private static int key(int x,int z){return (x<<10)^(z&1023);}
        void add(Point a,Point b,int width){
            Passage edge=new Passage(a,b,width);
            lines.add(edge);
            int r=width+14;
            for(int i=(Math.min(a.x,b.x)-r)>>6;i<=(Math.max(a.x,b.x)+r)>>6;i++)
            for(int j=(Math.min(a.z,b.z)-r)>>6;j<=(Math.max(a.z,b.z)+r)>>6;j++)
                bins.computeIfAbsent(key(i,j),k->new ArrayList<>()).add(edge);
        }
        public List<Passage> bin(int x,int z){return bins.get(key(x>>6,z>>6));}
        public double distance(int x,int z){return distance(bin(x,z),x,z);}
        public static double distance(List<Passage> bin,int x,int z){
            double min=1000;
            if(bin!=null)for(int i=0;i<bin.size();i++){
                Passage edge=bin.get(i);
                min=Math.min(min,edge.distance(x,z)-edge.width);
            }
            return min;
        }
        boolean clear(int x,int z,double r){
            // Segment bins already include the road width and a 14-block margin.
            int margin=Math.max(0,(int)Math.ceil(r)-14);
            for(int u=(x-margin)>>6;u<=(x+margin)>>6;u++)
            for(int v=(z-margin)>>6;v<=(z+margin)>>6;v++){
                var nearby=bins.get(key(u,v));
                if(nearby==null)continue;
                for(int i=0;i<nearby.size();i++){
                    var line=nearby.get(i);
                    if(line.distance(x,z)<r+line.width)return false;
                }
            }
            return true;
        }
    }
    public final Network streets=new Network(), tunnels=new Network();
    public final List<Lot> lots=new ArrayList<>();
    public final List<Room> rooms=new ArrayList<>(), sheared=new ArrayList<>();
    public final List<Point> stairs=new ArrayList<>();
    public final List<Breach> pits=new ArrayList<>();
    public final List<Approach> exits;
    public final CityFabric fabric;
    private final District d;
    public final int layer,style,growth,underStyle;
    private final int h;
    private final Rng random;
    private double cos,sin,scale;
    private int cx,cz;
    private Network net;
    public CityPlan(WorldLayout m,District d,int level){
        this.d=d;layer=level;h=d.half(level);style=d.style(level);growth=d.growth(level);
        if(h<=0)throw new IllegalArgumentException("no city");
        random=new Rng(PosHash.hash(d.seed(),level,0,883));
        underStyle=(d.legacyStyle(level)+1+random.nextInt(11))%12;
        cx=d.x();cz=d.z();
        net=streets;
        // Replay the original street draws so new surface plans never move a tunnel or pit.
        network(d.legacyStyle(level),h*.83,random.nextDouble()*Math.PI*2,false);
        if(style>=12){
            streets.lines.clear();
            streets.bins.clear();
            double heading=avenueAngle(d,level);
            cos=Math.cos(heading);sin=Math.sin(heading);
            precinct(style);
        }
        exits=m.exits(d,level);
        for(var road:exits)line(new Point(road.wx(Approach.START),road.wz(Approach.START)),
            new Point(road.x(),road.z()),8);
        net=tunnels;
        network(underStyle,h*.68,random.nextDouble()*Math.PI*2,true);
        underground();
        fabric=new CityFabric(m,d,this);
        // Leave the lot and street RNG untouched. Reconstruct a hall straddling
        // the tear on one of the former streets where the tunnel enters a breach.
        for(var pit:pits)scar(pit);
    }
    private void scar(Breach pit){
        long key=PosHash.hash(d.seed(),pit.x,pit.z,1301+layer);
        double a=Math.atan2(cz-pit.z,cx-pit.x)+(pick(key,31)-15)*.017;
        for(int k=0;k<24;k++){
            double t=a+((k%2==0?1:-1)*((k+1)/2))*.264;
            double u=Math.cos(t),v=Math.sin(t);
            int x=pit.x,z=pit.z;
            for(int i=0;i<pit.length+26;i++){
                x=pit.x+(int)Math.round(i*u);z=pit.z+(int)Math.round(i*v);
                if(pit.distance(x,z)>5)break;
            }
            if(pitDistance(x,z)<4 || !free(x,z,22))continue;
            boolean blocked=false;
            for(var r:rooms)if(Math.hypot(r.x-x,r.z-z)<r.size+21)blocked=true;
            for(var q:stairs)if(Math.hypot(q.x-x,q.z-z)<55)blocked=true;
            if(blocked)continue;
            var floor=new Point(x,z);
            sheared.add(new Room(x,z,new int[]{1,5,7}[pick(key>>>12,3)],18,key));
            // Join the closest surviving tube rather than drawing a road across the hole.
            Point target=null;
            double best=155;
            for(var line:tunnels.lines){
                Point q=line.a;
                double dist=Math.hypot(q.x-x,q.z-z);
                if(dist<best && pitDistance(q.x,q.z)>9){target=q;best=dist;}
            }
            if(target!=null)curve(floor,target,6);
            return;
        }
    }
    private Point at(double a,double b){
        return new Point(cx+(int)Math.round(scale*(a*cos-b*sin)),cz+(int)Math.round(scale*(a*sin+b*cos)));
    }
    private Point polar(double a,double r){return at(Math.cos(a)*r,Math.sin(a)*r);}
    private void line(Point a,Point b,int width){
        net.add(a,b,net==tunnels?Math.max(6,width):width);
    }
    private void arc(double a,double b,double r,double start,double end,int width){
        Point last=at(a+r*Math.cos(start),b+r*Math.sin(start));
        int n=Math.max(7,(int)(r*scale*(end-start)/42));
        for(int i=1;i<=n;i++){
            double t=start+(end-start)*i/n;
            Point p=at(a+r*Math.cos(t),b+r*Math.sin(t));
            line(last,p,width);last=p;
        }
    }
    // Coordinates in the city avenue frame, normalized by the street radius.
    private void precinct(int type){
        switch(type){
            case 12 -> { // Parallel housing canyons. Paired service streets flank the boulevard.
                for(int j=-2;j<=2;j++){
                    double v=j*.29,end=Math.sqrt(.94-v*v);
                    line(at(-end,v),at(end,v),j==0?11:5);
                }
                for(double u:new double[]{-.67,-.19,.31,.67})
                    line(at(u,-.58),at(u,.58),5);
            }
            case 13 -> { // Processional courts. Nested square cloisters and four gates.
                for(double r:new double[]{.23,.46,.70}){
                    for(int s:new int[]{-1,1}){
                        line(at(-r,s*r),at(r,s*r),6);
                        line(at(s*r,-r),at(s*r,r),6);
                        line(at(s*r,0),at(s*(r+.23),0),8);
                    }
                }
                line(at(0,-.96),at(0,.96),10);
            }
            case 14 -> { // Reservoir district. Racetrack quays with semicircular ends.
                for(double r:new double[]{.24,.51}){
                    arc(-.44,0,r,Math.PI/2,1.5*Math.PI,7);
                    arc(.44,0,r,-Math.PI/2,Math.PI/2,7);
                    for(int s:new int[]{-1,1})line(at(-.44,s*r),at(.44,s*r),6);
                }
                for(double u:new double[]{-.44,0,.44})line(at(u,-.82),at(u,.82),5);
                line(at(-.95,0),at(.95,0),8);
            }
            case 15 -> { // Three Y-shaped freight trunks with paired, tapering sidings.
                for(int k=0;k<3;k++){
                    double a=k*2*Math.PI/3,c=Math.cos(a),s=Math.sin(a);
                    line(at(0,0),polar(a,.99),10);
                    for(int j=1;j<=3;j++)for(int sign:new int[]{1,-1}){
                        double u=.22*j,v=sign*(.49-.06*j);
                        line(polar(a,u),at((u+.19)*c-v*s,(u+.19)*s+v*c),5);
                    }
                }
                arc(0,0,.31,0,2*Math.PI,5);
            }
            case MEMORIAL -> {
                // World-axis avenues centred between the ranks of slabs.
                for(int k=-h/160;k<=h/160;k++){
                    int a=160*k,b=(int)Math.sqrt((long)h*h-(long)a*a);
                    line(new Point(cx-b,cz+a),new Point(cx+b,cz+a),k==0?12:5);
                    line(new Point(cx+a,cz-b),new Point(cx+a,cz+b),k==0?12:5);
                }
            }
            default -> throw new IllegalArgumentException("Unknown precinct "+type);
        }
    }
    private void branch(Point origin,double angle,double r,int depth){
        int a=(int)(scale*r*Math.cos(angle)),b=(int)(scale*r*Math.sin(angle));
        Point end=new Point(origin.x+a,origin.z+b);
        line(origin,end,depth+4);
        if(depth>0)for(int side=-1;side<=1;side+=2)
            branch(end,angle+side*(.38+random.nextDouble()*.72),r*.64,depth-1);
    }
    private void network(int type,double size,double angle,boolean below){
        scale=size;cos=Math.cos(angle);sin=Math.sin(angle);
        Point center=at(0,0);double tau=2*Math.PI;
        int n=5+random.nextInt(4);
        switch(type){
            case 0 -> { // broken grid
                for(int k=-3;k<=3;k++){
                    double t=k*.248+random.nextDouble()*.064-.032,b=Math.sqrt(1-t*t);
                    line(at(-b,t),at(b,t+random.nextDouble()*.085),5);
                    line(at(t,-b),at(t-.03,b),k==0?9:4);
                }
            }
            case 1 -> {
                arc(0,0,.29,0,tau,9);
                for(int i=0;i<n;i++){
                    double t=tau*(i+random.nextDouble()*.34)/n;
                    line(polar(t,.29),polar(t,1),7);
                    if(i%3!=1)arc(0,0,.62,t,t+tau/n,4);
                }
            }
            case 2 -> { // dock roads follow the same river used by the fluid pass
                for(int side=-1;side<=1;side+=2){
                    Point prev=null;
                    for(int i=-16;i<=16;i++){
                        int u=(int)(size*.93*i/16);
                        int v=below?(int)(size*(.2*side+.17*Math.sin(i*.26))):(int)d.bank(u,layer)+(side>0?86:-50);
                        Point p=below?at(u/size,v/size):new Point(d.wx(u,v,layer),d.wz(u,v,layer));
                        if(prev!=null)line(prev,p,6);
                        if(i%5==0){
                            int b=v+side*(110+random.nextInt(123));
                            int end=u+random.nextInt(161)-80;
                            var dest=below?at(end/size,b/size):new Point(d.wx(end,b,layer),d.wz(end,b,layer));
                            curvature(p,dest,(random.nextDouble()-.5)*62,4);
                        }
                        prev=p;
                    }
                }
            }
            case 3 -> {
                for(int k=1;k<=3;k++)arc(.055*k,0,k*.255,0,tau,5+k);
                line(at(-.84,0),at(.96,0),6);
                line(at(-.4,-.74),at(.44,.74),4);
            }
            case 4 -> {for(int i=0;i<3;i++)branch(center,angle+tau*i/3,.39,3);}
            case 5 -> {
                for(int i=0;i<n-1;i++){
                    double t=tau*i/(n-1),r=.53+random.nextDouble()*.16;
                    line(center,polar(t,r),6);
                    arc(r*Math.cos(t),r*Math.sin(t),.18+random.nextDouble()*.1,t,t+tau,5);
                }
            }
            case 6 -> { // rail comb
                line(at(-1,0),at(1,0),10);
                for(int i=-4;i<=4;i++){
                    double a=i*.195,r=.38+random.nextDouble()*.32;
                    line(at(a-.11,-r),at(a,0),4);line(at(a,0),at(a+.18,r*.92),5);
                }
            }
            case 7 -> {
                for(int j=-2;j<=2;j++){
                    Point prev=null;
                    for(int i=-12;i<=12;i++){
                        Point p=at(i*.069,j*.28+.17*Math.sin(.28*i+j*.46));
                        if(prev!=null)line(prev,p,j==0?8:5);prev=p;
                    }
                }
                line(at(-.53,-.8),at(-.32,.7),5);line(at(.64,.6),at(.31,-.65),6);
            }
            case 8 -> { // delta fan
                for(int i=0;i<n;i++)line(at(-.8,0),polar((i/(n-1.)-.5)*2.68,.94),6);
                arc(-.8,0,.79,-1,1,6);arc(-.8,0,1.26,-.7,.7,4);
            }
            case 9 -> {
                Point prev=center;
                for(int i=1;i<=155;i++){
                    Point p=polar(i*.115,.04+.006*i);
                    line(prev,p,7);prev=p;
                    if(i%35==0)line(p,polar(i*.115+.1,.32+.006*i),4);
                }
            }
            case 10 -> { // twin hubs
                for(int side=-1;side<=1;side+=2){
                    double a=side*.45;
                    arc(a,0,.30,0,tau,8);
                    for(int i=0;i<5;i++)line(at(a,0),at(a+.40*Math.cos(i*1.26),.70*Math.sin(i*1.26)),4);
                }
                line(at(-.5,-.2),at(.5,.24),8);
            }
            default -> {
                List<Point> nodes=new ArrayList<>();nodes.add(center);
                for(int i=0;i<24;i++){
                    Point p=polar(random.nextDouble()*tau,.21+random.nextDouble()*.78);
                    nodes.sort(Comparator.comparingDouble(q->Math.hypot(q.x-p.x,q.z-p.z)));
                    line(p,nodes.get(0),6);
                    if(i>1)line(p,nodes.get(1),4);
                    nodes.add(p);
                }
            }
        }
    }
    public double pitDistance(int x,int z){
        double best=1000;
        for(int i=0;i<pits.size();i++)best=Math.min(best,pits.get(i).distance(x,z));
        return best;
    }
    private boolean free(int x,int z,int r){
        if(Math.hypot(x-cx,z-cz)+r>h*.845 || d.rail(x,z,layer,r) || d.channel(x,z,layer,2*r))return false;
        for(Lift p:d.lifts())if((p.layer()==layer||p.layer()+1==layer)&&p.touches(x,z,44+r))return false;
        return true;
    }
    private void underground(){
        // Link independent rings, combs and cul-de-sacs with bowed cross passages.
        var center=new Point(cx,cz);
        var base=List.copyOf(tunnels.lines);
        for(int i=0;i<6;i++){
            Point p=base.get(i*base.size()/6).a;
            curve(center,p,25+random.nextInt(48));
        }
        for(int k=0;k<2;k++){
            for(int n=0;n<500;n++){
                Point p=polar(random.nextDouble()*6.283,.28+.66*random.nextDouble());
                if(!free(p.x,p.z,40) || k>0 && Math.hypot(p.x-stairs.getFirst().x,p.z-stairs.getFirst().z)<h*.45)continue;
                stairs.add(p);curve(center,p,72);break;
            }
        }
        if(layer>0){
            int count=1+random.nextInt(3);
            for(int k=0;k<count;k++)for(int trial=0;trial<250;trial++){
                int r=trial>60?26:26+random.nextInt(52);
                int len=trial<30 && k==0 && (d.seed()&3)==0?112+random.nextInt(86):r+random.nextInt(16);
                Point p=polar(random.nextDouble()*6.283,.52+random.nextDouble()*.55);
                if(!free(p.x,p.z,len+22) || pitDistance(p.x,p.z)<len+40)continue;
                if(stairs.stream().anyMatch(q->Math.hypot(p.x-q.x,p.z-q.z)<len+74))continue;
                double t=random.nextDouble()*Math.PI;
                pits.add(new Breach(p.x,p.z,len,r,Math.cos(t),Math.sin(t),random.nextDouble()*6));
                curve(center,p,53);break;
            }
        }
        var paths=List.copyOf(tunnels.lines);
        for(int i=0;i<160;i++){
            var path=paths.get(random.nextInt(paths.size()));
            double t=random.nextDouble();
            int x=(int)Math.round(path.a.x+t*(path.b.x-path.a.x)),z=(int)Math.round(path.a.z+t*(path.b.z-path.a.z));
            int r=13+random.nextInt(10);
            if(pitDistance(x,z)<r+8 || rooms.stream().anyMatch(q->Math.hypot(x-q.x,z-q.z)<q.size+r+16)
                || stairs.stream().anyMatch(q->Math.hypot(x-q.x,z-q.z)<r+42))continue;
            if(d.lifts().stream().anyMatch(p->p.touches(x,z,45+r)))continue;
            rooms.add(new Room(x,z,random.nextInt(8),r,random.nextLong()));
        }
    }
    private void curve(Point a,Point b,double bend){
        curvature(a,b,bend,7);
    }
    private void curvature(Point a,Point b,double bend,int width){
        double dx=b.x-a.x,dz=b.z-a.z,q=Math.max(1,Math.hypot(dx,dz));
        Point last=a;
        for(int i=1;i<=12;i++){
            double t=i/12.,k=Math.sin(t*Math.PI)*bend/q;
            Point p=new Point((int)Math.round(a.x+dx*t-dz*k),(int)Math.round(a.z+dz*t+dx*k));
            line(last,p,width);last=p;
        }
    }
    static final int[][] THEME={
        {3,4,7,8,14,18,20,21,22,25,26},
        {0,1,1,2,5,6,12,19,23,24,26},
        {6,10,13,15,16,17,19,24,27,28}
    };
}
