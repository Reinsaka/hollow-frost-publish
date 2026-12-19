package dev.hollowfrost.world.layout;

import java.util.*;
import static dev.hollowfrost.world.layout.CityPlan.*;
import static dev.hollowfrost.world.layout.WorldLayout.*;

/** Route between actual lobbies. The route finder knows no chunks, and never loads one. */
public final class Skyways {
    public final byte[] decks,broken,axes;
    public final List<Span> spans=new ArrayList<>();
    public final List<List<Integer>> stops=new ArrayList<>();
    public final int cut;
    public record Span(int a,int b,int tier,int[] path,double loss){}
    private final CityFabric f;
    private final int n;
    Skyways(CityFabric f){
        this.f=f;n=f.n;decks=new byte[n*n];broken=new byte[n*n];axes=new byte[n*n];
        var planner=new Router();
        for(int j=0;j<CityFabric.DECK.length;j++)planner.connect(j);
        boolean ruins=f.d.devastated(f.level);
        var bridges=spans.stream().filter(s->s.tier>0&&s.path.length>7)
            .sorted(Comparator.comparingDouble(Span::loss)).toList();
        // A span inside the body of a tower is a corridor, not a bridge.
        var exposed=new ArrayList<Span>();
        for(var link:bridges){
            for(int i:link.path)if(f.roof(i)<CityFabric.DECK[link.tier]&&!planner.protectedBay[i]){
                exposed.add(link);break;
            }
        }
        vulnerable=exposed.size();
        int target=f.intact?0:(int)Math.round(vulnerable*(ruins?.35+pick(f.salt,16)*.01:.10+pick(f.salt,6)*.01));
        int gaps=0;
        for(var link:exposed){
            if(gaps>=target)break;
            int[] path=link.path;
            int at=-1,bit=1<<link.tier,h=CityFabric.DECK[link.tier];
            for(int r=0;r<path.length;r++){
                int i=path[(path.length-1)/2+((r%2==0)?-r/2:(r+1)/2)];
                if(f.roof(i)<h&&!planner.protectedBay[i]&&(broken[i]&bit)==0){at=i;break;}
            }
            if(at<0)continue;
            int width=ruins?2:1;
            for(int v=-width;v<=width;v++)for(int u=-width;u<=width;u++){
                int i=at+v*n+u;
                if(planner.protectedBay[i]||f.roof(i)>=h)continue;
                broken[i]|=(byte)bit;
            }
            gaps++;
        }
        cut=gaps;
    }
    public final int vulnerable;
    public boolean open(int i,int tier){return (decks[i]&~broken[i]&(1<<tier))!=0;}
    private final class Router {
        final boolean[] blocked=new boolean[n*n],ground=new boolean[n*n],protectedBay=new boolean[n*n];
        final int[] cost=new int[n*n],via=new int[n*n],stamp=new int[n*n];
        final int[] offsets={-1,1,-n,n};
        int epoch;
        boolean[] wall;
        Router(){
            var d=f.d;
            for(int i=0;i<n*n;i++){
                if(!f.land.get(i)){blocked[i]=true;continue;}
                int x=f.x(i),z=f.z(i);
                // A lift ending one world layer below must not push a station
                // entrance out of its platform onto an unrelated street.
                for(var lift:d.lifts())if((lift.layer()==f.level||lift.layer()+1==f.level)
                        && lift.touches(x,z,43))blocked[i]=true;
                for(var q:f.exchanges)if(Math.abs(q.cross(x,z))<=14&&q.along(x,z)>-24&&q.along(x,z)<=36)
                    blocked[i]=true;
                if(f.plan.pitDistance(x,z)<6)ground[i]=true;
                // Do not tunnel through station stairs when carving roads.
                for(var p:f.stations){
                    int u=d.along(x,z,f.level)-d.railOffset(f.level);
                    int v=d.across(x,z,f.level)-d.across(p.x(),p.z(),f.level);
                    if(Math.abs(v+1)<=17 && Math.abs(Math.abs(u)-13)<=3)blocked[i]=true;
                }
                for(var e:f.plan.stairs)if(Math.abs(e.x()-12-x)<=21&&Math.abs(e.z()-z)<=7)ground[i]=true;
                if(d.water(f.level)){
                    int u=d.along(x,z,f.level);
                    int k=Math.floorDiv(u,170+pick(d.seed()>>>4,65));
                    if(d.channel(x,z,f.level,2) && Math.abs(u-d.bridge(f.level,k))>5 && f.owner[i]==0)ground[i]=true;
                }
            }
            for(var lot:f.lots){
                int c=f.index(lot.x(),lot.z());
                for(int a=-1;a<=1;a++)for(int b=-3;b<=0;b++)blocked[c+a+b*n]=true;
                for(int a=-2;a<=2;a++)for(int b=-3;b<=3;b++)protectedBay[c+a+b*n]=true;
            }
            for(int i=0;i<ground.length;i++)ground[i]|=blocked[i];
            for(var lot:f.lots){
                int i=f.index(lot.x(),lot.z()+8);
                if(blocked[i])throw new IllegalStateException("obstructed lobby "+lot);
                ground[i]=false;
            }
        }
        void connect(int tier){
            wall=tier==0?ground:blocked;
            var list=new ArrayList<Integer>();stops.add(list);
            for(var q:f.exchanges){
                var p=q.port();list.add(f.index(p.x(),p.z()));
            }
            if(tier<=1)for(var p:f.stations){
                int delta=f.d.east(f.level)?0:3;
                list.add(f.index(p.x()+delta,p.z()+3-delta));
            }
            if(tier==0){
                for(var q:f.plan.exits)list.add(f.index(q.wx(Approach.START),q.wz(Approach.START)));
                for(var e:f.plan.stairs)list.add(f.index(e.x()-32,e.z()));
                for(var p:f.d.lifts())if(p.layer()==f.level||p.layer()+1==f.level)
                    list.add(f.index(p.x()+48,p.z()));
            }
            for(var lot:f.lots){
                int i=f.index(lot.x(),lot.z()+8);
                if(tier>=2&&lot.height()<CityFabric.DECK[tier]+10)continue;

                // A high deck serves selected groups of towers. Spread access
                // points by a minimum separation, retaining mandatory hubs.
                if(tier>0){
                    int spacing=tier==1?15:tier==2?22:30;
                    if(tier==3&&!f.core.get(i))spacing+=8;
                    boolean near=false;
                    for(int k=0;k<list.size();k++)if(distance(i,list.get(k))<spacing*spacing){near=true;break;}
                    if(near)continue;
                }
                list.add(i);
            }
            for(int k=0;k<list.size();k++){
                int i=list.get(k);
                // Endpoints of inherited facilities may fall within the outer margin of an exclusion.
                if(wall[i]){
                    int best=0,dist=999;
                    for(int a=-5;a<=5;a++)for(int b=-5;b<=5;b++){
                        int j=i+a+b*n;
                        if(!wall[j]&&a*a+b*b<dist){best=j;dist=a*a+b*b;}
                    }
                    if(best==0){list.remove(k--);continue;}
                    list.set(k,best);
                }
                protectedBay[list.get(k)]=true;
            }
            if(tier==2 && f.plan.style>=12)trunks(list,tier);
            int size=list.size();
            int[] best=new int[size],prev=new int[size],degree=new int[size];
            Arrays.fill(best,Integer.MAX_VALUE);best[0]=0;
            for(int k=0;k<size;k++){
                int v=-1;
                for(int j=0;j<size;j++)if(best[j]>=0&&(v<0||best[j]<best[v]))v=j;
                if(k>0){
                    add(list.get(prev[v]),list.get(v),tier);
                    degree[prev[v]]++;degree[v]++;
                }
                best[v]=-1;
                for(int i=0;i<size;i++)if(best[i]>0){
                    int r=distance(list.get(v),list.get(i));
                    if(r<best[i]){prev[i]=v;best[i]=r;}
                }
            }
            // Close neighbourhood loops. Alternate branches use different towers at each tier.
            var loops=new HashSet<Long>();
            for(int i=0;i<size;i++)if(degree[i]<=1 || tier==0&&degree[i]==2&&i%6==0){
                int other=-1,limit=65*65;
                for(int j=0;j<size;j++)if(i!=j&&prev[i]!=j&&prev[j]!=i&&degree[j]<5){
                    int r=distance(list.get(i),list.get(j));
                    if(r<limit){other=j;limit=r;}
                }
                if(other>=0&&loops.add(((long)Math.min(i,other)<<32)|Math.max(i,other))){
                    add(list.get(i),list.get(other),tier);degree[other]++;
                    if(degree[other]==1)prev[other]=i;
                }
            }
        }
        // Route the +60 through-lines first. Each waypoint also enters the
        // ordinary lobby graph, so even a bypass has a walkable connection.
        void trunks(List<Integer> stops,int tier){
            switch(f.plan.style){
                case 12 -> {
                    for(int s:new int[]{-1,1})
                        through(stops,tier,-.62,s*.24,0,s*.24,.62,s*.24);
                }
                case 13 -> through(stops,tier,-.38,-.38,.38,-.38,.38,.38,-.38,.38,-.38,-.38);
                case 14 -> through(stops,tier,-.57,0,-.36,-.2,.36,-.2,.57,0,.36,.2,-.36,.2,-.57,0);
                case 15 -> {
                    for(int j=0;j<3;j++)through(stops,tier,0,0,.7*Math.cos(j*2*Math.PI/3),.7*Math.sin(j*2*Math.PI/3));
                }
            }
        }
        void through(List<Integer> stops,int tier,double... uv){
            double h=f.d.half(f.level),c=h*Math.cos(f.angle),s=h*Math.sin(f.angle);
            int last=-1;
            for(int k=0;k<uv.length;k+=2){
                double u=uv[k],v=uv[k+1];
                int i=f.index(f.d.x()+(int)Math.round(c*u-s*v),f.d.z()+(int)Math.round(s*u+c*v));
                int best=-1,r=1000;
                for(int a=-12;a<=12;a++)for(int b=-12;b<=12;b++){
                    int t=i+a+b*n;
                    if(!wall[t] && a*a+b*b<r){best=t;r=a*a+b*b;}
                }
                if(best<0)continue;
                if(!stops.contains(best))stops.add(best);
                protectedBay[best]=true;
                if(last>=0)add(last,best,tier);
                last=best;
            }
        }
        int distance(int a,int b){
            int dx=a%n-b%n,dz=a/n-b/n;
            return dx*dx+dz*dz+Math.abs(dx*dz)/2;
        }
        void add(int a,int b,int tier){
            if(a==b)return;
            int[] route=path(a,b,tier);
            if(route==null){
                // A canal, crater or collapsed ground approach can split the street grid.
                // Cross the gap on a structural deck, still avoiding all vertical cores.
                wall=blocked;route=path(a,b,tier);wall=tier==0?ground:blocked;
            }
            if(route==null)throw new IllegalStateException("isolated lobby "+a+" "+b+" "+tier+" "+f.d);
            int j=route[route.length/2];
            boolean wide=tier>0;
            for(int i:route){
                axes[i]|=(byte)(1<<tier);
                decks[i]|=(byte)(1<<tier);
                if(wide)for(int v=-1;v<=1;v++)for(int u=-1;u<=1;u++)
                    if(!wall[i+n*v+u])decks[i+n*v+u]|=(byte)(1<<tier);
            }
            double loss=Math.sin(f.x(j)/108.+f.salt%47)+Math.cos(f.z(j)/116.+f.salt%29)
                +PosHash.unit(f.salt,a,b,tier,1940)*.6;
            spans.add(new Span(a,b,tier,route,loss));
        }
        // Prefer two straight runs with one corner. Score both alternatives
        // against the layout's avenues, already built trunks and tower walls.
        int runCost(int a,int b,int bit){
            if(a==b)return 0;
            int step=Integer.signum(b-a)*(a/n==b/n?1:n),sum=0;
            for(int i=a+step;;i+=step){
                if(wall[i])return 1000000;
                sum+=(decks[i]&bit)!=0?0:f.arterial.get(i)?1:f.owner[i]==0?2:5;
                if(i==b)return sum;
            }
        }
        int[] elbow(int a,int b,int tier){
            int c=a/n*n+b%n,d=b/n*n+a%n,bit=1<<tier;
            int x=runCost(a,c,bit)+runCost(c,b,bit);
            int z=runCost(a,d,bit)+runCost(d,b,bit);
            if(Math.min(x,z)>=1000000)return null;
            int k=x<z || x==z&&f.d.east(f.level)?c:d;
            int[] out=new int[1+Math.abs(a%n-b%n)+Math.abs(a/n-b/n)];
            int j=0;
            out[j++]=a;
            for(int end:new int[]{k,b}){
                int step=Integer.signum(end-a)*(a/n==end/n?1:n);
                while(a!=end){a+=step;out[j++]=a;}
            }
            return out;
        }
        // Obstructions require an orthogonal detour. Penalize rapid turns.
        long[] heap=new long[2048];
        int heapSize;
        void push(int i,int g,int target){
            int a=Math.abs(i%n-target%n),b=Math.abs(i/n-target/n);
            long v=((long)(g+10*(a+b))<<32)|(i&0xffffffffL);
            if(++heapSize==heap.length)heap=Arrays.copyOf(heap,heapSize*2);
            int j=heapSize;
            while(j>1&&heap[j>>1]>v){heap[j]=heap[j>>1];j>>=1;}
            heap[j]=v;
        }
        int pop(){
            int i=(int)heap[1],j=1;
            long v=heap[heapSize--];
            while(2*j<=heapSize){
                int k=2*j;if(k<heapSize&&heap[k+1]<heap[k])k++;
                if(heap[k]>=v)break;
                heap[j]=heap[k];j=k;
            }
            heap[j]=v;
            return i;
        }
        int[] path(int a,int b,int tier){
            int[] direct=elbow(a,b,tier);
            if(direct!=null)return direct;
            epoch++;heapSize=0;cost[a]=0;stamp[a]=epoch;push(a,0,b);
            while(heapSize>0){
                int i=pop();
                if(i==b){
                    int len=1;
                    for(int c=b;c!=a;c=via[c])len++;
                    int[] path=new int[len];path[0]=a;
                    for(int c=b;c!=a;c=via[c])path[--len]=c;
                    return path;
                }
                if(stamp[i]==-epoch)continue;
                stamp[i]=-epoch;
                for(int j=0;j<4;j++){
                    int t=i+offsets[j];
                    if(wall[t]||stamp[t]==-epoch)continue;
                    int turn=i==a||i-via[i]==offsets[j]?0:26;
                    int g=cost[i]+10+turn+((decks[t]&(1<<tier))!=0?0:f.arterial.get(t)?1:f.owner[t]!=0?5:2);
                    if(stamp[t]!=epoch||g<cost[t]){
                        stamp[t]=epoch;cost[t]=g;via[t]=i;push(t,g,b);
                    }
                }
            }
            return null;
        }
    }
}
