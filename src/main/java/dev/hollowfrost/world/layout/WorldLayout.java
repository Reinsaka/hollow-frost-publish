package dev.hollowfrost.world.layout;

import dev.hollowfrost.HollowConfig;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public final class WorldLayout {
    public static final int PITCH=1856, FAMILIES=34, STYLES=17, MEMORIAL=16;
    public enum BiomeKind { SNOWFIELD, BARRENS, HIGHLAND, DISTRICT }
    public record TerrainSample(int groundY,BiomeKind biome,double mountain,District district) {
        public boolean urban(){return district!=null;}
    }
    public record Lift(int x,int z,int layer,int index) {
        public long flightWear(long worldSeed,int group){
            long key=PosHash.hash(worldSeed,x,z,layer,813);
            return PosHash.hash(key,group,0,846);
        }
        public boolean powered(){return index==0;}
        public boolean wreck(){return index>=2;}
        public boolean touches(int x0,int z0,int margin){return Math.abs(x-x0)<=margin && Math.abs(z-z0)<=margin;}
    }
    public record Lot(int x,int z,int y,int layer,int family,int height,long seed,boolean abandoned) {
        // Every intermediate floor has enough headroom. Non-occupied roof machinery is separate.
        public int podium(){
            if(family>=21)return Math.max(10,(height-10)/10*10);
            return switch(family) {
                case 0,6,7,10,12,13,15,16,17,18,19,20 -> 20;
                case 3,8 -> Math.max(10,(height/20)*10);
                case 5 -> (height-15)/10*10;
                default -> (height-6)/10*10;
            };
        }
        public int floorsTop(){
            return switch(family){
                case 0,6,10,12,13,17,19 -> (height-5)/10*10;
                default -> podium();
            };
        }
    }
    public record District(int i,int j,int x,int z,int a,int b,int c,long seed,List<Lift> lifts){
        public int half(int l){return l==0?a:l==1?b:c;}
        // A city-layer draw has its own salt. Changing damage never consumes a layout random number.
        public boolean devastated(int l){return half(l)>0 && style(l)!=MEMORIAL && pick(PosHash.hash(seed,l,0,1181),5)==0;}
        public double loss(int l){return .79+pick(PosHash.hash(seed,l,0,1182),17)*.01;}
        // Preserve the original hydrology, lift headings and subsurface random stream.
        public int legacyStyle(int l){return pick(PosHash.hash(seed,l,0,771),12);}
        public int style(int l){
            if(pick(PosHash.hash(seed,l,0,3001),STYLES)==MEMORIAL)return MEMORIAL;
            int draw=pick(PosHash.hash(seed,l,0,2901),16);
            return draw<12?legacyStyle(l):draw;
        }
        public int growth(int l){return pick(PosHash.hash(seed,l,0,772),3);}
        public boolean east(int l){return (PosHash.hash(seed,l,0,773)&1)==0;}
        public int along(int px,int pz,int l){return east(l)?pz-z:px-x;}
        public int across(int px,int pz,int l){return east(l)?px-x:pz-z;}
        public int wx(int u,int v,int l){return x+(east(l)?v:u);}
        public int wz(int u,int v,int l){return z+(east(l)?u:v);}
        public double distance(int l){return Math.hypot(x,z)-half(l);}
        // Smooth lobes stay entirely inside the exclusion circle used during selection.
        public double edge(int dx,int dz,int l){
            int h=half(l);
            if(h==0)return 0;
            double phase=(seed&255)*.02454+l;
            double t=Math.atan2(dz,dx);
            return h*(.924+.043*Math.sin(3*t+phase)+.022*Math.cos(5*t-phase)+.011*Math.sin(8*t+2*phase));
        }
        public boolean contains(int px,int pz,int l){
            int dx=px-x,dz=pz-z,h=half(l);
            if(h==0||Math.abs(dx)>h||Math.abs(dz)>h)return false;
            int r=dx*dx+dz*dz;
            if(r<h*h*.715)return true;
            double limit=edge(dx,dz,l);
            return r<=limit*limit;
        }
        public boolean water(int l){return half(l)>0 && (legacyStyle(l)==2 || l==0 && pick(seed>>>7,5)!=0);}
        public double bank(int u,int l){
            double phase=(seed>>>21&255)*.02454+l;
            double base=legacyStyle(l)==2?0:half(l)*.50*((seed&4)==0?-1:1);
            double slope=((int)(seed>>>32&31)-15)*(legacyStyle(l)==2?.036:.017);
            double bend=156+((seed>>>48)&63);
            return base+u*slope+64*Math.sin(u/bend+phase)+18*Math.cos(u/82.-phase);
        }
        public int length(int l){return half(l)==0?0:(int)(half(l)*(legacyStyle(l)==2?1.08:.81));}
        public boolean channel(int px,int pz,int l,int margin){
            if(!water(l))return false;
            int u=along(px,pz,l);
            if(Math.abs(u)>length(l)+margin)return false;
            double v=across(px,pz,l)-bank(u,l);
            return v>=-38-margin && v<=80+margin;
        }
        public int railOffset(int l){return pick(PosHash.hash(seed,l,1,774),201)-100;}
        public int bridge(int l,int k){
            int period=170+pick(seed>>>4,65);
            return k*period+period/2+pick(PosHash.hash(seed,l,k,854),85)-42;
        }
        public double main(int u,int l){
            double phase=(seed>>>35&255)*.02454;
            return bank(u,l)+54+10*Math.sin(u/69.+phase)+6*Math.cos(u/35.-phase);
        }
        public boolean rail(int px,int pz,int l,int margin){
            return half(l)>0 && Math.abs(along(px,pz,l)-railOffset(l))<=30+margin && Math.abs(across(px,pz,l))<=half(l)*.77+margin;
        }
    }
    public static double near(int x,int z,int radius) {
        return Math.hypot(Math.max(0,Math.abs(x)-radius),Math.max(0,Math.abs(z)-radius));
    }
    public static int threshold(int layer){return layer==0?600:layer==1?1000:3500;}
    private final int ox,oz;
    private final long seed;
    private final HollowConfig settings;
    private final NoiseField noise;
    private final ConcurrentHashMap<Long,District> cells=new ConcurrentHashMap<>(), zones=new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Long,CityPlan> plans=new ConcurrentHashMap<>();
    public final boolean intact;
    public WorldLayout(long seed,HollowConfig settings) {this(seed,settings,false);}
    public WorldLayout(long seed,HollowConfig settings,boolean intact) {
        this.intact=intact;
        this.seed=seed;this.settings=settings;noise=new NoiseField(seed);
        double angle=6.28318530718*noise.hash01(0,0,101);
        int r=size(noise.hash(0,0,422),0)+822+pick(noise.hash(0,0,102),195);
        ox=(int)Math.round(r*Math.cos(angle));oz=(int)Math.round(r*Math.sin(angle));
    }
    public long seed(){return seed;}
    public NoiseField noise(){return noise;}
    public HollowConfig settings(){return settings;}
    public int sea(){return settings.base()-1;}
    public static int pick(long h,int bound){return Math.floorMod(h,bound);}
    public int ix(int x){return Math.floorDiv(x-ox+PITCH/2,PITCH);}
    public int iz(int z){return Math.floorDiv(z-oz+PITCH/2,PITCH);}
    private static long id(int i,int j){return ((long)i<<32)^(j&0xffffffffL);}
    private static <T> void trim(ConcurrentHashMap<Long,T> map,int limit){
        if(map.size()<=limit)return;
        var keys=map.keySet().iterator();
        for(int n=0;n<limit/8 && keys.hasNext();n++)map.remove(keys.next());
    }
    public District cell(int i,int j){
        long k=id(i,j);
        var d=cells.get(k);if(d!=null)return d;
        trim(cells,1536);
        return cells.computeIfAbsent(k,key->select(i,j));
    }
    // One random proposal per search bin. Lower random priority wins every conflict.
    // Only immutable proposals are inspected, never the order chunks requested them in.
    private record Proposal(int x,int z,int radius,long seed,long priority){}
    private int size(long key,int l){
        return Math.clamp((int)(1113*Math.sqrt(settings.coverage(l)))+pick(PosHash.hash(key,l,0,332),91)-45,520,780);
    }
    private Proposal proposal(int i,int j){
        long s=noise.hash(i,j,422);
        boolean first=i==0&&j==0;
        int x=ox+i*PITCH+(first?0:pick(noise.hash(i,j,111),PITCH)-PITCH/2);
        int z=oz+j*PITCH+(first?0:pick(noise.hash(i,j,112),PITCH)-PITCH/2);
        if(!first && Math.hypot(x,z)<size(s,0)+1050)return null;
        return new Proposal(x,z,Math.max(size(s,0),Math.max(size(s,1),size(s,2))),s,first?Long.MIN_VALUE:noise.hash(i,j,113));
    }
    private static final District EMPTY=new District(0,0,0,0,0,0,0,0,List.of());
    private District select(int i,int j){
        var c=proposal(i,j);if(c==null)return EMPTY;
        for(int u=i-2;u<=i+2;u++)for(int v=j-2;v<=j+2;v++){
            if(u==i&&v==j)continue;
            var p=proposal(u,v);
            if(p==null || p.priority>c.priority || p.priority==c.priority && id(u,v)>id(i,j))continue;
            if(Math.hypot(c.x-p.x,c.z-p.z)<c.radius+p.radius+702)return EMPTY;
        }
        int x=c.x,z=c.z;
        long s=c.seed;
        int a=size(s,0),b=size(s,1),h=size(s,2);
        // Leave room for channel ends as well as the city envelope.
        if(Math.hypot(x,z)<1000+b+270)b=0;
        if(b==0 || Math.hypot(x,z)<3500+h+270)h=0;
        var towers=new ArrayList<Lift>();
        var d=new District(i,j,x,z,a,b,h,s,towers);
        for(int l=0;l<2;l++){
            if(d.half(l+1)==0)break;
            int n=3+(pick(PosHash.hash(s,l,0,451),5)<3?1:0);
            symmetricPiers(d,l,n,towers);
        }
        return new District(i,j,x,z,a,b,h,s,List.copyOf(towers));
    }
    public static double avenueAngle(District d,int layer){
        if(d.legacyStyle(layer)==2)return d.east(layer)?Math.PI/2:0;
        var rand=new Rng(PosHash.hash(d.seed,layer,0,883));
        rand.nextInt(11);
        return rand.nextDouble()*Math.PI*2;
    }

    // Test whole reflected groups. Snap the final centres to single-chunk cabins.
    private static void symmetricPiers(District d,int l,int n,List<Lift> existing){
        double heading=avenueAngle(d,l);
        var rand=new Rng(PosHash.hash(d.seed,l,0,452));
        int radius=Math.min(d.half(l),d.half(l+1));
        var group=new ArrayList<Lift>(4);
        for(int i=0;i<16000;i++){
            group.clear();
            double a=heading+(i%2)*Math.PI;
            double offset=i<900?0:(rand.nextDouble()-.5)*(i<4500?.24:.58);
            double c=Math.cos(a),s=Math.sin(a);
            double back=.12+.60*rand.nextDouble(),front=.12+.60*rand.nextDouble();
            double wing=.13+.57*rand.nextDouble(),tail=.13+.57*rand.nextDouble();
            double shift=(rand.nextDouble()-.5)*(i<100?0:i<600?.4:.95);
            for(int k=0;k<n;k++){
                double u=k<2?-back:front,v=k<2?(k==0?wing:-wing):n==3?0:(k==2?tail:-tail);
                u+=shift;v+=offset;
                if(u*u+v*v>.73)break;
                int x=((d.x+(int)Math.round(radius*(u*c-v*s)))&~15)+8;
                int z=((d.z+(int)Math.round(radius*(u*s+v*c)))&~15)+8;
                boolean blocked=false;
                for(int t=l;t<=l+1;t++){
                    int across=d.across(x,z,t);
                    double bank=d.bank(d.along(x,z,t),t);
                    if(d.rail(x,z,t,25) || d.water(t)&&across>bank-91&&across<bank+126
                       || Math.hypot(x-d.x,z-d.z)+44>d.edge(x-d.x,z-d.z,t))blocked=true;
                }
                for(var p:existing)if(p.touches(x,z,95))blocked=true;
                for(var p:group)if(p.touches(x,z,93))blocked=true;
                if(blocked)break;
                group.add(new Lift(x,z,l,pick(PosHash.hash(d.seed,k,l,491),10)));
            }
            if(group.size()==n){existing.addAll(group);return;}
        }
    }
    public District local(int x,int z){
        int a=x>>6,b=z>>6;
        long k=id(a,b);
        District known=zones.get(k);
        if(known!=null)return known;
        trim(zones,8192);
        int cx=(a<<6)+32,cz=(b<<6)+32;
        District best=EMPTY;double distance=1300;
        for(int i=ix(cx-1300);i<=ix(cx+1300);i++)for(int j=iz(cz-1300);j<=iz(cz+1300);j++){
            var d=cell(i,j);
            if(d.a==0)continue;
            double r=Math.hypot(d.x-cx,d.z-cz)-Math.max(d.a,Math.max(d.b,d.c));
            if(r<distance){best=d;distance=r;}
        }
        zones.put(k,best);return best;
    }
    private final ConcurrentHashMap<Long,List<Approach>> roads=new ConcurrentHashMap<>();
    public List<Approach> exits(District d,int level){
        if(d.half(level)==0)return List.of();
        trim(roads,1024);
        return roads.computeIfAbsent(id(d.i*3+level,d.j),k->Approach.plan(d,level));
    }
    public District districtAt(int x,int z){District d=local(x,z);return d.contains(x,z,0)?d:null;}
    public CityPlan plan(District d,int l){
        long k=id(d.i*3+l,d.j);
        var found=plans.get(k);if(found!=null)return found;
        trim(plans,18);
        return plans.computeIfAbsent(k,key->new CityPlan(this,d,l));
    }
    public boolean hasDeck(int x,int z,int l){return hasDeck(local(x,z),x,z,l);}
    public boolean hasDeck(District d,int x,int z,int l){
        long r=threshold(l);
        return (long)x*x+(long)z*z>=r*r && (d.half(l)==0 || Math.abs(x-d.x)>900 || Math.abs(z-d.z)>900 ||
            plan(d,l).pitDistance(x,z)>=0);
    }
    public static final int FIELD=256;
    public record Outpost(int x,int z,int y,long seed,int type,int scheme,int theme){
        public boolean fallen(){return (type==2||type==4||type==3) && pick(PosHash.hash(seed,x,z,1184),10)<4;}
    }
    public Outpost outpost(int i,int j,int l){
        return outpost(i,j,l,false);
    }
    public Outpost outpost(int i,int j,int l,boolean linesOnly){
        long s=noise.hash(i,j,935+l);
        int t=pick(s>>>16,100);
        // Only fill previously vacant fields. Five of nine minor site types
        // are wrecks, tilted ruins, broken piers, stelae or factory ruins.
        int threshold=l==0?80:65;
        int type=t<14?0:1+pick(s>>>25,9);
        if(t>=threshold){
            int extra=(t-threshold)*2+pick(PosHash.hash(s,i,j,3002),2);
            if(extra>=(l==0?22:17))return null;
            type=switch(pick(PosHash.hash(s,i,j,3003),5)){
                case 0->1;case 1->6;case 2->7;case 3->8;default->9;
            };
        }
        if(linesOnly && type!=3 && type!=4)return null;
        int room=pick(s>>>16,100)<14?70:44;
        int x=i*FIELD+room+pick(s,FIELD-2*room),z=j*FIELD+room+pick(s>>>9,FIELD-2*room);
        if(pick(s>>>16,100)>=14 && (pick(s>>>25,9)>=1&&pick(s>>>25,9)<=3)){
            x=i*FIELD+84+pick(s,88);z=j*FIELD+84+pick(s>>>9,88);
        }
        if(near(x,z,88)<(l==0?145:threshold(l)))return null;
        District d=local(x,z);
        if(d.half(l)>0 && (Math.hypot(x-d.x,z-d.z)<d.half(l)+126 || d.channel(x,z,l,175)))return null;
        return new Outpost(x,z,settings.y(l)+relief(x,z,l,d),s,type,pick(s>>>33,5),pick(s>>>41,3));
    }
    public long wildernessSeed(int x,int z){return noise.hash(x,z,61);}
    public long oreSeed(int x,int z){return noise.hash(x,z,62);}
    public BiomeKind biomeKindAt(int x,int z){return sample(x,z).biome();}
    public int relief(int x,int z,int l,District d){
        double radius=Math.hypot(x,z);
        if(l==0 && radius<=48)return 2;
        if(l>0 && radius<=threshold(l)+12)return 0;
        double gap=Math.hypot(x-d.x,z-d.z)-d.half(l);
        if(d.half(l)>0 && gap<75)gap=Math.hypot(x-d.x,z-d.z)-d.edge(x-d.x,z-d.z,l);
        if(d.half(l)>0 && gap<=0)return 0;
        double a=noise.value(x/242.,z/242.,521+l),b=noise.value(x/82.,z/82.,522+l);
        double w=noise.value(x/418.,z/418.,523+l)*2.5+2.5;
        double u=x*.61+z*.79+44*b;
        double v=Math.abs(noise.value(x/115.,z/127.,581+l));
        int k=(int)Math.floor(w);
        double blend=NoiseField.smoothstep(.27,.73,w-k);
        double h=shape(k,a,b,u,v)*(1-blend)+shape(k+1,a,b,u,v)*blend;
        if(d.half(l)>0)h*=NoiseField.smoothstep(0,68,gap);
        if(l>0)h*=NoiseField.smoothstep(threshold(l)+12,threshold(l)+52,radius);
        if(l==0)h=2+(h-2)*NoiseField.smoothstep(48,114,radius);
        return Math.clamp((int)Math.round(h),-10,10);
    }
    private static double shape(int type,double a,double b,double u,double v){
        return switch(type){
            case 0->4*a+4*Math.sin(u/18)+b;
            case 1->3*b+3-10*Math.exp(-12*a*a);
            case 2->8*Math.tanh(4*a)+2*b;
            case 3->6*b-5*v;
            case 4->8*a-4+2*b;
            default->3*a+9*v+2*b-2;
        };
    }
    // One entire catchment belongs to a field. Never clip a pond on a chunk or plot boundary.
    public record Basin(int x,int z,int level,int width,int depth,double cos,double sin){
        public double shore(NoiseField noise,int px,int pz){
            int a=px-x,b=pz-z;
            if(width==0 || Math.abs(a)>59 || Math.abs(b)>59)return 100;
            double u=(a*cos+b*sin)/width,v=(a*sin-b*cos)/depth;
            return (Math.sqrt(u*u+v*v)-1)*depth+noise.value(px/16.,pz/16.,1273)*3;
        }
    }
    private static final Basin DRY=new Basin(0,0,0,0,0,0,0);
    private final ConcurrentHashMap<Long,Basin> basins=new ConcurrentHashMap<>();
    public Basin basin(int i,int j){
        long k=id(i,j);
        var b=basins.get(k);
        if(b!=null)return b;
        trim(basins,512);
        return basins.computeIfAbsent(k,key->{
            long s=noise.hash(i,j,1270);
            if(pick(s,100)>=48)return DRY;
            int x=i*FIELD+65+pick(s>>>9,126),z=j*FIELD+65+pick(s>>>21,126);
            District d=local(x,z);
            if(Math.hypot(x,z)<195 || d.a>0&&(Math.hypot(x-d.x,z-d.z)<d.a+135 || d.channel(x,z,0,150)))return DRY;
            var o=outpost(i,j,0);
            if(o!=null && near(x-o.x,z-o.z,o.type==0||o.type>=2&&o.type<=4?84:45)<60)return DRY;
            if(relief(x,z,0,d)>1)return DRY;
            double a=(s>>>34&255)*.02454;
            return new Basin(x,z,settings.base()-7,21+pick(s>>>42,12),17+pick(s>>>49,6),Math.cos(a),Math.sin(a));
        });
    }
    public TerrainSample sample(int x,int z){return sample(x,z,local(x,z),basin(x>>8,z>>8));}
    public TerrainSample sample(int x,int z,District d,Basin basin){
        if(d.contains(x,z,0))return new TerrainSample(settings.base(),BiomeKind.DISTRICT,0,d);
        double mask=noise.fbm(x/224.,z/224.,3,21);
        double high=quantile(settings.rock()/.85), dry=quantile(settings.barren()/.85);
        BiomeKind kind=Math.hypot(x,z)<96?BiomeKind.SNOWFIELD:mask>high?BiomeKind.HIGHLAND:mask < -dry?BiomeKind.BARRENS:BiomeKind.SNOWFIELD;
        int top=settings.base()+relief(x,z,0,d);
        if(basin.width>0){
            double r=basin.shore(noise,x,z);
            if(r<=0)top=basin.level;
            else if(r<12)top=basin.level+1+(int)Math.round((top-basin.level-1)*NoiseField.smoothstep(3,12,r));
        }
        return new TerrainSample(top,kind,NoiseField.smoothstep(high-.03,high+.27,mask),null);
    }
    private static final double[] q={1,.666,.603,.558,.522,.491,.466,.444,.424,.405,.387,.37,.354,.339,.325,.311,.298,.285,.272,.260,.248,.236,.225,.214,.203,.193,.183,.173,.164,.155,.145,.136,.128,.12,.112,.104,.096,.088,.080,.072,.065,.058,.051,.044,.037,.03,.024,.018,.012,.006,0};
    private static double quantile(double p) {
        double v=Math.clamp(p*100,0,49.999); int k=(int)v;
        return q[k]+(v-k)*(q[k+1]-q[k]);
    }
    public static final class Rng {
        private long state;
        public Rng(long seed){state=seed;}
        public long nextLong(){return NoiseField.splitMix(state+=0x9E3779B97F4A7C15L);}
        public int nextInt(int bound){return bound<=1?0:pick(nextLong(),bound);}
        public boolean nextBoolean(){return (nextLong()&1L)==1;}
        public float nextFloat(){return (float)((nextLong()>>>40)*0x1.0p-24);}
        public double nextDouble(){return (nextLong()>>>11)*0x1.0p-53;}
    }
}
