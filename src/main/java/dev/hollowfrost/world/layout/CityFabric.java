package dev.hollowfrost.world.layout;

import java.util.*;
import static dev.hollowfrost.world.layout.WorldLayout.*;
import static dev.hollowfrost.world.layout.CityPlan.*;

/** A bay is four blocks square. Districts share no mutable or global planning state. */
public final class CityFabric {
    public final boolean intact;
    public final int n,x0,z0,level,base;
    public final District d;
    public final CityPlan plan;
    public final short[] owner;
    public final byte[] rise;
    // Optional cut elevations, separate from original massing and transport.
    private final short[] cut;
    public int remaining(int i){return cut==null ? roof(i):cut[i];}
    public final BitSet core=new BitSet(), land=new BitSet(), arterial=new BitSet();
    public int covered,inner;
    public final List<Exchange> exchanges=new ArrayList<>();
    public final List<Point> stations=new ArrayList<>();
    public final List<Lot> lots;
    public record Court(int x,int z,int kind,boolean east){}
    public final List<Court> courts;
    public record Slab(int x,int z,int height,boolean east){}
    public final List<Slab> memorials;
    public static final int LIBRARY=33;
    public boolean memorial(){return plan.style==MEMORIAL;}
    public final Skyways ways;
    public final long salt;
    public final double angle;
    private final double cos,sin;
    private final int h;
    public static final int[] DECK={0,30,60,100};
    public record Exchange(int x,int z,boolean east){
        public int along(int a,int b){return east?a-x:b-z;}
        public int cross(int a,int b){return east?b-z:a-x;}
        public int wx(int a,int b){return x+(east?a:b);}
        public int wz(int a,int b){return z+(east?b:a);}
        public Point port(){return new Point(wx(-32,0),wz(-32,0));}
    }
    public int index(int x,int z){return ((z-z0)>>2)*n+((x-x0)>>2);}
    public int x(int i){return x0+4*(i%n)+2;}
    public int z(int i){return z0+4*(i/n)+2;}
    public Lot at(int i){return owner[i]==0?null:lots.get(owner[i]-1);}
    public int roof(int i){return rise[i]*10;}
    public int localHeight(int i,int dx,int dz) {
        int a=roof(i);
        if(dx==0||dx==3)a=Math.min(a,roof(i+(dx==0?-1:1)));
        if(dz==0||dz==3)a=Math.min(a,roof(i+(dz==0?-n:n)));
        return a;
    }
    CityFabric(WorldLayout map,District d,CityPlan plan){
        intact=map.intact;this.d=d;this.plan=plan;lots=plan.lots;level=plan.layer;base=map.settings().y(level);
        angle=avenueAngle(d,level);cos=Math.cos(angle);sin=Math.sin(angle);
        salt=PosHash.hash(d.seed(),level,plan.style,1901);
        h=d.half(level);n=(h+3)/4*2+20;
        x0=d.x()-2*n;z0=d.z()-2*n;
        owner=new short[n*n];rise=new byte[n*n];
        var planner=new Planner(map);
        planner.build();
        ways=new Skyways(this);
        courts=memorial()?List.of():planner.courts();
        memorials=memorial()?planner.ranks():List.of();
        cut=intact?null:new short[n*n];
        if(!intact&&!memorial())planner.collapse();
    }

    private final class Planner {
        final WorldLayout map;
        final int[] dirs={-1,1,-n,n};
        final int[] score=new int[n*n],dist=new int[n*n],queue=new int[n*n];
        final boolean[] build=new boolean[n*n],spine=new boolean[n*n],reserved=new boolean[n*n];
        final short[] nearest=new short[n*n];
        final List<Point> sites=new ArrayList<>();
        final Rng rng=new Rng(salt);
        final int pitch=plan.growth==1?76:plan.growth==0?84:92;
        Planner(WorldLayout m){map=m;}
        void build(){
            zone();
            ramps();
            if(memorial())return;
            sites();
            districts();
            massing();
        }
        // Rank the core before placing any building. Count its streets and public spaces.
        void zone(){
            int[] bins=new int[4096];
            for(var route:plan.streets.lines){
                int x1=route.a().x(),z1=route.a().z(),dx=route.b().x()-x1,dz=route.b().z()-z1;
                int steps=1+Math.max(Math.abs(dx),Math.abs(dz))/2;
                for(int k=0;k<=steps;k++){
                    int x=x1+dx*k/steps,z=z1+dz*k/steps;
                    if(Math.abs(x-d.x())>h||Math.abs(z-d.z())>h)continue;
                    int ix=index(x,z);
                    spine[ix]=true;
                    if(route.width()>=7){spine[ix+1]=spine[ix-1]=spine[ix+n]=spine[ix-n]=true;}
                }
            }
            for(int i=0;i<n*n;i++){
                int px=x(i),pz=z(i),dx=px-d.x(),dz=pz-d.z();
                if(!d.contains(px,pz,level))continue;
                land.set(i);
                double u=dx*cos+dz*sin,v=dz*cos-dx*sin,r=Math.sqrt(dx*dx+dz*dz);
                int a=d.along(px,pz,level),b=d.across(px,pz,level);
                double bank=d.bank(a,level);
                boolean water=d.water(level)&&Math.abs(a)<=d.length(level)+20
                      && (Math.abs(b-bank)<36 || Math.abs(b-d.main(a,level))<11);
                if(spine[i])arterial.set(i);
                boolean obstacle=water||d.rail(px,pz,level,-5)||plan.pitDistance(px,pz)<7;
                for(var lift:d.lifts()) if(lift.touches(px,pz,44))obstacle=true;
                for(var entry:plan.stairs) if(Math.abs(px-entry.x()+12)<24 && Math.abs(pz-entry.z())<10)obstacle=true;
                double rank=switch(plan.style){
                    case 0 -> Math.max(Math.abs(u),Math.abs(v))+.11*r;
                    case 1 -> Math.abs(r-.28*h)+.18*r;
                    case 2 -> Math.abs(Math.abs(b-bank)-.18*h)+.40*Math.abs(a);
                    case 3 -> Math.abs(Math.hypot(u-.14*h,v)-.4*h)+r*.22;
                    case 4 -> r*(.82-.22*Math.cos(3*Math.atan2(v,u)));
                    case 5 -> r*.4+Math.abs(r-.47*h)*.5-.08*h*Math.cos(Math.atan2(v,u)*5);
                    case 6 -> Math.abs(v)+.41*Math.abs(u);
                    case 7 -> Math.abs(v-.13*h*Math.sin(u*.007))+.4*Math.abs(u);
                    case 8 -> Math.abs(v)*.84+Math.abs(u)*.62-.16*u;
                    case 9 -> r+.11*h*Math.sin(Math.atan2(v,u)-r*.022);
                    case 12 -> .38*Math.abs(u)+Math.abs(v);
                    case 13 -> Math.abs(Math.max(Math.abs(u),Math.abs(v))-.34*h)+r*.14;
                    case 14 -> Math.abs(Math.hypot(Math.max(0,Math.abs(u)-.365*h),v)-.31*h)+.13*r;
                    case 15 -> r*(.89-.37*Math.cos(3*Math.atan2(v,u)));
                    case 10 -> Math.hypot(Math.abs(u)-.39*h,v);
                    default -> r+.16*h*map.noise().value(px/177.,pz/183.,2001);
                };
                // Prefer developable banks to open water, shafts or voids.
                score[i]=Math.clamp(1100+(int)rank+(obstacle?450:spine[i]?28:0),0,4095);
                bins[score[i]]++;
                reserved[i]=obstacle;
                build[i]=!obstacle && !spine[i] && (r<h*.83||r<d.edge(dx,dz,level)-5);
            }
            int need=land.cardinality()/2,k=0;
            while(bins[k]<need)need-=bins[k++];
            for(int i=land.nextSetBit(0);i>=0;i=land.nextSetBit(i+1))
                if(score[i]<k||score[i]==k&&need-->0)core.set(i);
            for(int j=-16;j<=16;j++){
                int v=j*40+22,u=d.railOffset(level);
                if(Math.abs(v)>h*.75-12 || d.channel(d.wx(u,v,level),d.wz(u,v,level),level,40))continue;
                int band=Math.floorDiv(j,4);
                if(Math.floorMod(j,4)==pick(PosHash.hash(d.seed(),level,band,244),4))
                    stations.add(new Point(d.wx(u+17,v,level),d.wz(u+17,v,level)));
            }
        }
        void ramps(){
            int count=4+h/210;
            for(int turn=0;turn<count;turn++){
                for(int t=0;t<150;t++){
                    double a=angle+turn*Math.PI*2/count+(rng.nextDouble()-.5)*.94;
                    double radius=h*(.24+rng.nextDouble()*.46);
                    int i=index(d.x()+(int)(Math.cos(a)*radius),d.z()+(int)(Math.sin(a)*radius));
                    var q=new Exchange(x(i),z(i),Math.abs(Math.cos(a))>.707);
                    boolean ok=true;
                    for(var old:exchanges)if(Math.hypot(q.x-old.x,q.z-old.z)<146)ok=false;
                    if(!ok || !core.get(i))continue;
                    for(int x=-40;x<=36&&ok;x+=4)for(int z=-16;z<=16;z+=4){
                        int j=index(q.wx(x,z),q.wz(x,z));
                        if(reserved[j]||!land.get(j)||!build[j]&&!spine[j]){ok=false;break;}
                    }
                    if(!ok)continue;
                    exchanges.add(q);
                    for(int x=-40;x<=36;x+=4)for(int z=-16;z<=16;z+=4)build[index(q.wx(x,z),q.wz(x,z))]=false;
                    break;
                }
            }
        }
        void put(double u,double v){
            int x=d.x()+(int)Math.round(u*cos-v*sin),z=d.z()+(int)Math.round(u*sin+v*cos);
            if(Math.abs(x-d.x())>h||Math.abs(z-d.z())>h)return;
            int at=index(x,z);
            int best=-1,delta=1000;
            for(int a=-5;a<=5;a++)for(int b=-5;b<=5;b++){
                int i=at+a+b*n;
                if(a*a+b*b<delta&&valid(i)){best=i;delta=a*a+b*b;}
            }
            if(best>=0)seed(best);
        }
        boolean valid(int i){
            if(!build[i]||dist[i]<4)return false;
            return score[i]>=56*56;
        }
        void seed(int i){
            sites.add(new Point(x(i),z(i)));
            for(int b=-25;b<=25;b++)for(int a=-25;a<=25;a++){
                int j=i+a+b*n;
                if(j<0||j>=n*n)continue;
                int r=(a*a+b*b)*16;
                if(r<score[j]&&Math.abs(x(j)-x(i))<=100){
                    score[j]=r;nearest[j]=(short)sites.size();
                }
            }
        }
        void ring(double u,double v,double r,double start,double turn){
            int k=Math.max(3,(int)Math.round(r*turn/pitch));
            for(int j=0;j<k;j++){
                double a=start+turn*j/k;
                put(u+r*Math.cos(a),v+r*Math.sin(a));
            }
        }
        void sites(){
            // Distance to excluded cells. Keep the complete stairs and south lobby inside one lot.
            int end=0;
            Arrays.fill(score,999999);
            for(int i=0;i<n*n;i++)if(build[i])dist[i]=9999;else queue[end++]=i;
            for(int k=0;k<end;k++){
                int j=queue[k];if(j<n+1||j>=n*n-n-1)continue;
                for(int a=-1;a<=1;a++)for(int b=-1;b<=1;b++){
                    int t=j+a+b*n;if(dist[t]>dist[j]+1){dist[t]=dist[j]+1;queue[end++]=t;}
                }
            }
            double tau=2*Math.PI;
            int p=pitch;
            switch(plan.style){
                case 12 -> {
                    for(int j=-3;j<=2;j++)for(int k=-h/76;k<=h/76;k++)
                        put((k+.5)*76,(j+.5)*.29*h*.83);
                }
                case 13 -> {
                    for(double r=.115*h*.83;r<.70*h;r+=.23*h*.83){
                        int count=Math.max(2,(int)Math.round(2*r/p));
                        for(int k=0;k<count;k++)for(int s:new int[]{-1,1}){
                            double a=-r+(k+.5)*2*r/count;
                            put(a,s*r);put(s*r,a);
                        }
                    }
                }
                case 14 -> {
                    double bend=.44*h*.83;
                    for(double r=.12*h*.83;r<.7*h;r+=.26*h*.83){
                        for(double u=-bend+p*.5;u<bend;u+=p){put(u,r);put(u,-r);}
                        ring(-bend,0,r,Math.PI/2,Math.PI);
                        ring(bend,0,r,-Math.PI/2,Math.PI);
                    }
                }
                case 15 -> {
                    for(int k=0;k<3;k++){
                        double a=tau*k/3;
                        for(double u=p;u<h;u+=p)for(int s:new int[]{-1,1})
                            for(double v=p*.53;v<Math.min(u*1.5,h*.5);v+=p)
                                put(u*Math.cos(a)-s*v*Math.sin(a),u*Math.sin(a)+s*v*Math.cos(a));
                    }
                }
                case 0,6,7,2 -> {
                    int width=plan.style==6?66:p,depth=plan.style==6?108:p;
                    for(int j=-h/depth-1;j<=h/depth;j++)
                    for(int k=-h/width-1;k<=h/width;k++){
                        double u=(k+.5+(plan.style==0?(j&1)*.33:0))*width;
                        double v=(j+.5)*depth;
                        if(plan.style==7)v+=h*.13*Math.sin(u*.007+j*.43);
                        if(plan.style==2){
                            int a=(int)u;
                            v=(d.bank(a,level)+(j<0?-22:39)+v)*(d.east(level)?-1:1);
                            u=a;
                        }
                        put(u,v);
                    }
                }
                case 1,3,8,10 -> {
                    for(int side:new int[]{1,-1}){
                        if(side<0&&plan.style!=10)continue;
                        for(double r=p*.68;r<h*2;r+=p){
                            if(plan.style==8)ring(-h*.8,0,r,-1.35,2.7);
                            else if(plan.style==10){if(r<h*.6)ring(side*.45*h,0,r,0,tau);}
                            else ring(plan.style==3?.18*r:0,0,r,plan.style==1?.26:r*.003,tau);
                        }
                    }
                }
                case 5 -> {
                    for(int j=0;j<5;j++)for(int k=1;k<=3;k++)
                        ring(.57*h*Math.cos(tau*j/5),.57*h*Math.sin(tau*j/5),p*k,0,tau);
                }
                case 9 -> {for(double t=1;t<=21;t+=p/((.05+.047*t)*h)){
                    double r=h*(.05+.047*t);put(r*Math.cos(t),r*Math.sin(t));}}
                default -> {
                    for(var road:plan.streets.lines){
                        double a=road.a().x()-d.x(),b=road.a().z()-d.z();
                        double dx=road.b().x()-road.a().x(),dz=road.b().z()-road.a().z(),len=Math.max(1,Math.hypot(dx,dz));
                        for(int k=0;k<len;k+=p)for(int side:new int[]{1,-1}){
                            double u=a+(k*dx-side*dz*42)/len,v=b+(k*dz+side*dx*42)/len;
                            put(u*cos+v*sin,v*cos-u*sin);
                        }
                    }
                }
            }
            // Fill unserved bays in order of setback, never with random scattered buildings.
            for(int min:new int[]{16,11,7,4})
                for(int i=0;i<n*n;i++)if(dist[i]>=min&&score[i]>(min==4?64:75)*(min==4?64:75))seed(i);
        }

        // A connected expansion from each entrance, prioritized by setback.
        // This allows deep wings around corners without stranded fragments.
        final int[] head=new int[513],next=new int[n*n];
        int high;
        void offer(int i){
            if(!build[i]||nearest[i]==0)return;
            build[i]=false;
            int k=Math.clamp(dist[i]*24+(core.get(i)?64:0)-score[i]/125,0,512);
            next[i]=head[k];head[k]=i;high=Math.max(high,k);
        }
        // Two vacant 4x4 bays around each footprint, including diagonal corners.
        // Once a rival wing claims a bay the setback can only grow.
        boolean clearance(int i){
            for(int z=-2;z<=2;z++)for(int x=-2;x<=2;x++){
                int k=owner[i+z*n+x];
                if(k!=0&&k!=nearest[i])return false;
            }
            return true;
        }
        void districts(){
            int end=0;
            for(int i=n+1;i<n*n-n-1;i++)if(build[i]){
                dist[i]=100;
                for(int a:dirs)if(!build[i+a]||nearest[i]!=nearest[i+a]){
                    dist[i]=1;queue[end++]=i;break;
                }
            }
            for(int k=0;k<end;k++){
                int i=queue[k];
                for(int a:dirs)if(dist[i+a]>dist[i]+1){dist[i+a]=dist[i]+1;queue[end++]=i+a;}
            }
            int target=(int)(land.cardinality()*(.472+.014*plan.growth+pick(salt,25)*.001));
            int goal=(int)(core.cardinality()*(.628+pick(salt>>>8,40)*.001));
            for(var p:sites){
                int i=index(p.x(),p.z());
                for(int a=-3;a<=3;a++)for(int b=-3;b<=3;b++){
                    int t=i+a+b*n;
                    if(!build[t]||nearest[t]!=nearest[i]||!clearance(t))throw new IllegalStateException("stair core outside its lot");
                    owner[t]=nearest[i];build[t]=false;
                    covered++;if(core.get(t))inner++;
                }
            }
            for(int i=0;i<n*n;i++)if(owner[i]!=0)for(int a:dirs)if(nearest[i+a]==owner[i])offer(i+a);
            int count=0;
            while(high>=0){
                int i=head[high];if(i==0){high--;continue;}
                head[high]=next[i];
                boolean inside=core.get(i);
                if(inside?inner>=goal:covered-inner>=target-goal){queue[count++]=i;continue;}
                if(!clearance(i))continue;
                owner[i]=nearest[i];covered++;if(inside)inner++;
                for(int a:dirs)if(nearest[i+a]==owner[i])offer(i+a);
            }
            // If an outer band is cut by a river, finish with available adjoining wings.
            int floor=(int)Math.ceil(core.cardinality()*.61);
            for(int k=0;k<count && (covered<target||inner<floor);k++){
                int i=queue[k];boolean inside=core.get(i);
                if(inside&&inner>=core.cardinality()*.69)continue;
                if(!inside&&covered>=target)continue;
                if(!clearance(i))continue;
                owner[i]=nearest[i];covered++;if(inside)inner++;
                for(int a:dirs)if(build[i+a]&&nearest[i+a]==owner[i]){
                    build[i+a]=false;queue[count++]=i+a;
                }
            }
            // A clipped field of narrow Voronoi wings may exhaust one owner's
            // share. Reassign unused bays to a connected neighbour, retaining
            // the same setback, entrances and reserved traffic corridors.
            for(int pass=0;inner<floor&&pass<8;pass++){
                int before=inner;
                candidate:for(int i=core.nextSetBit(0);i>=0&&inner<floor;i=core.nextSetBit(i+1)){
                    if(owner[i]!=0||reserved[i]||spine[i])continue;
                    for(int a:dirs)if(owner[i+a]!=0){
                        for(var q:exchanges)if(Math.abs(q.along(x(i),z(i)))<=42&&Math.abs(q.cross(x(i),z(i)))<=19)continue candidate;
                        nearest[i]=owner[i+a];
                        if(!clearance(i))continue candidate;
                        owner[i]=nearest[i];covered++;inner++;continue candidate;
                    }
                }
                if(before==inner)break;
            }
        }
        // Fit small public works in real gaps after routing. A 17x17 footprint
        // stays within five clear bays. Independent RNG keeps collapse order stable.
        List<Court> courts(){
            var result=new ArrayList<Court>();
            var draw=new Rng(PosHash.hash(salt,0,0,2903));
            int start=draw.nextInt(2);
            candidate: for(int k=0;k<2400 && result.size()<6;k++){
                int i=draw.nextInt(n*n);
                if(!land.get(i)||owner[i]!=0||reserved[i]||ways.decks[i]!=0)continue;
                int a=x(i),b=z(i);
                if(d.channel(a,b,level,16)||d.rail(a,b,level,14))continue;
                for(var c:result)if(Math.hypot(c.x-a,c.z-b)<135)continue candidate;
                for(var q:exchanges)if(Math.abs(q.along(a,b))<52&&Math.abs(q.cross(a,b))<28)continue candidate;
                for(var e:plan.stairs)if(Math.abs(e.x()-12-a)<36&&Math.abs(e.z()-b)<20)continue candidate;
                for(int u=-2;u<=2;u++)for(int v=-2;v<=2;v++){
                    int j=i+u+v*n;
                    if(!land.get(j)||owner[j]!=0||reserved[j]||ways.decks[j]!=0)continue candidate;
                }
                if(!plan.streets.clear(a,b,13))continue;
                result.add(new Court(a,b,(start+result.size())%2,draw.nextBoolean()));
            }
            return List.copyOf(result);
        }
        // Keep each monument whole. Skip a complete site at a breach, lift,
        // track, road or entrance instead of slicing a tower into fragments.
        List<Slab> ranks(){
            var result=new ArrayList<Slab>();
            boolean east=d.east(level);
            for(int row=-10;row<10;row++)next:for(int k=-10;k<10;k++){
                int cx=d.x()+80*k+40,cz=d.z()+80*row+40;
                if(Math.hypot(cx-d.x(),cz-d.z())>h-36)continue;
                if(d.rail(cx,cz,level,34)||d.channel(cx,cz,level,48))continue;
                for(var q:exchanges)if(Math.abs(q.along(cx,cz))<69&&Math.abs(q.cross(cx,cz))<44)continue next;
                for(var p:d.lifts())if(p.touches(cx,cz,72))continue next;
                for(var e:plan.stairs)if(Math.abs(cx-e.x()+12)<56&&Math.abs(cz-e.z())<40)continue next;
                for(int a=-28;a<=28;a+=4)for(int b=-16;b<=16;b+=4){
                    int i=index(cx+(east?a:b),cz+(east?b:a));
                    if(!land.get(i)||reserved[i]||ways.decks[i]!=0||spine[i])continue next;
                }
                int band=Math.abs((east?row:k)*2+1);
                result.add(new Slab(cx,cz,Math.max(88,166-5*band),east));
            }
            return List.copyOf(result);
        }
        int library;
        void massing(){
            int total=sites.size();
            int[] area=new int[total];
            for(int id:owner)if(id>0)area[id-1]++;
            for(int k=0;k<total;k++)if(area[k]>area[library])library=k;
            for(int k=0;k<total;k++){
                Point q=sites.get(k);
                long key=PosHash.hash(salt,q.x(),q.z(),1228);
                int[] theme=CityPlan.THEME[level];
                int family=pick(key,10)<7?theme[pick(key>>>8,theme.length)]:pick(key>>>8,LIBRARY);
                // Keep old families in every district. The new typologies cluster by street.
                if(plan.style>=12 && pick(PosHash.hash(salt,q.x()>>7,q.z()>>7,2902),10)<5)
                    family=29+plan.style-12;
                if(k==library)family=LIBRARY;
                boolean center=core.get(index(q.x(),q.z()));
                int height=center?130+pick(key>>>24,6)*10:70+pick(key>>>24,6)*10;
                if(center&&level==2&&pick(key>>>16,14)==0)height=210+10*pick(key,6);
                lots.add(new Lot(q.x(),q.z(),base,level,family,height,key,false));
            }
            for(int i=0;i<n*n;i++)if(owner[i]!=0){
                Lot lot=at(i);
                int a=x(i)-lot.x(),b=z(i)-lot.z();
                double u=a*cos+b*sin,v=b*cos-a*sin;
                int tier=lot.height()/10,shape=lot.family()%8;
                if(Math.abs(a)>12||Math.abs(b)>12){
                    boolean lip=switch(lot.family()){
                        case LIBRARY -> Math.max(Math.abs(a),Math.abs(b))>24;
                        case 29 -> Math.abs(v)>15; // ribbon housing
                        case 30 -> Math.max(Math.abs(a),Math.abs(b))>19; // sanctuary
                        case 31 -> a*a+b*b>22*22; // cylindrical filtration house
                        case 32 -> Math.min(Math.abs(u),Math.abs(v))>11; // cruciform fan works
                        default -> switch(shape){
                        case 0->Math.abs(u)>20||Math.abs(v)>23;
                        case 1->Math.abs(v)>19;
                        case 2->Math.abs(u)>17&&v>0;
                        case 3->Math.hypot(a,b)>27;
                        case 4->u+v>24||u-v< -23;
                        case 5->Math.abs(u)>22&&Math.abs(v)>11;
                        case 6->Math.abs(u)>22;
                        default->v< -15||u>26;
                        };
                    };
                    if(lip)tier=3+pick(lot.seed()>>>26,4);
                    else if(dist[i]<=2&&shape!=1)tier-=2;
                }
                rise[i]=(byte)Math.max(3,tier);
            }
            // Descending flood from each stair core. A room cannot sit higher than
            // the highest continuous floor that connects it to the landing.
            Arrays.fill(head,0);
            Arrays.fill(dist,0);
            for(var b:lots){
                int i=index(b.x(),b.z()),k=rise[i];
                dist[i]=k;next[i]=head[k];head[k]=i;
            }
            for(int k=26;k>=1;k--)while(head[k]!=0){
                int i=head[k];head[k]=next[i];
                for(int a:dirs)if(owner[i+a]==owner[i]&&dist[i+a]==0){
                    int t=i+a,r=Math.min(k,rise[t]);
                    dist[t]=r;rise[t]=(byte)r;next[t]=head[r];head[r]=t;
                }
            }
            for(int i=0;i<n*n;i++)if(owner[i]!=0&&dist[i]==0)
                throw new IllegalStateException("unreachable building wing "+i);
        }

        // Called once after all floor extents, stair cores, lobbies, routes and
        // interchange ports are fixed. No collapse decision can reroute a span.
        void collapse(){
            int total=lots.size();
            var order=new ArrayList<Integer>();
            double[] losses=new double[total];
            for(int k=0;k<total;k++){
                Point q=sites.get(k);
                order.add(k);
                losses[k]=map.noise().value(q.x()/136.,q.z()/136.,731+level)+rng.nextDouble()*.45;
            }
            // The reading hall is a public landmark. Preserve one accessible
            // library without changing the number of wrecked buildings.
            losses[library]=Double.POSITIVE_INFINITY;
            order.sort(Comparator.comparingDouble(i->losses[i]));
            boolean ruined=d.devastated(level);
            int gone=ruined?Math.max(3*total/4+1,(int)Math.round(total*d.loss(level))):
                (int)Math.round(total*map.settings().abandonedChance());
            var wreck=new BitSet();
            for(int k=0;k<gone;k++)wreck.set(order.get(k));
            for(int k=wreck.nextSetBit(0);k>=0;k=wreck.nextSetBit(k+1)){
                Lot a=lots.get(k);
                lots.set(k,new Lot(a.x(),a.z(),a.y(),a.layer(),a.family(),a.height(),a.seed(),true));
            }
            for(int i=land.nextSetBit(0);i>=0;i=land.nextSetBit(i+1)){
                if(owner[i]==0)continue;
                Lot a=at(i);
                int top=roof(i);
                if(a.abandoned()){
                    int dx=x(i)-a.x(),dz=z(i)-a.z(),ruin=pick(a.seed()>>>14,10);
                    int along=switch(pick(a.seed(),4)){case 0->dx;case 1->dz;case 2->-dx;default->-dz;};
                    int fracture=pick(PosHash.hash(a.seed(),dx>>3,dz>>3,2211),11)-5;
                    int shear=ruin>=8 ? 12+along/3+fracture :
                        a.height()*(ruin>=5?5:8)/10+along*2+fracture;
                    top=Math.clamp(shear,3,top);
                }
                cut[i]=(short)top;
            }
        }
    }
}
