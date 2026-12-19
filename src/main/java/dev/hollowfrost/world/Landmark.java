package dev.hollowfrost.world;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.MapCodec;
import dev.hollowfrost.world.gen.*;
import dev.hollowfrost.world.layout.WorldLayout;
import net.minecraft.core.*;
import net.minecraft.world.level.levelgen.structure.*;
import java.util.*;

/** Registry entries for /locate. The terrain pass owns placement, so no structure set
 * places an additional copy. Searches inspect plans and never load a distant chunk. */
public final class Landmark extends Structure {
    public static final MapCodec<Landmark> CODEC=simpleCodec(Landmark::new);
    public static final StructureType<Landmark> TYPE=()->CODEC;
    public Landmark(StructureSettings settings){super(settings);}
    @Override public StructureType<?> type(){return TYPE;}
    @Override protected Optional<GenerationStub> findGenerationPoint(GenerationContext c){return Optional.empty();}

    private static final String[] BUILDINGS=("switching_tower apartments courtyard furnace freight_shed terminal archives "+
        "reservoir pump_house exchange radio_station greenhouse terraces library pipe_works sanctuary cistern signal_spire turbine_house sky_court hangar substation crescent_dock slab_housing twin_silo cooling_ring sorting_hall cenotaph gatehouse ribbon_residence light_shrine filtration_house blower_works grand_library").split(" ");
    private static final String[] COURTS={"rain_organ","lamp_gallery"};
    private static final String[] PRECINCTS={"canyon_city","cloister_city","basin_city","sidings_city","memorial_rows"};
    private static final String[] CITIES={"city_lower","city_middle","city_upper"};
    private static final String[] STATIONS={"station","station_middle","station_upper"};
    private static final class Search {
        final Map<String,Holder<Structure>> keys=new HashMap<>();
        final BlockPos origin;
        Pair<BlockPos,Holder<Structure>> hit;
        long distance=Long.MAX_VALUE;
        Search(BlockPos origin){this.origin=origin;}
        void offer(String name,int x,int y,int z){
            var h=keys.get(name);if(h==null)return;
            long a=x-(long)origin.getX(),b=z-(long)origin.getZ();
            long r=a*a+b*b;
            if(r<distance){distance=r;hit=Pair.of(new BlockPos(x,y,z),h);}
        }
        void lot(WorldLayout.Lot l){
            if(l==null)return;
            offer(BUILDINGS[l.family()],l.x(),l.y()+1,l.z()+8);
            if(l.abandoned())offer("abandoned",l.x(),l.y()+1,l.z()+8);
        }
    }
    public static Pair<BlockPos,Holder<Structure>> nearest(WorldLayout m,HolderSet<Structure> targets,BlockPos origin,int radius){
        var s=new Search(origin);
        for(var h:targets)if(h.value() instanceof Landmark)h.unwrapKey().ifPresent(k->s.keys.put(k.location().getPath(),h));
        if(s.keys.isEmpty())return null;
        s.offer("shelter",0,m.settings().base()+3,0);
        if(s.keys.size()==1 && s.hit!=null)return s.hit;
        boolean lots=s.keys.containsKey("abandoned") || Arrays.stream(BUILDINGS).anyMatch(s.keys::containsKey);
        boolean courts=Arrays.stream(COURTS).anyMatch(s.keys::containsKey);
        int x=origin.getX(),z=origin.getZ();
        boolean rural=Arrays.stream(Remnants.NAMES).anyMatch(s.keys::containsKey) ||
            s.keys.containsKey("fallen_tower")||s.keys.containsKey("fallen_poles")||s.keys.containsKey("frozen_lake");
        for(int dist=0;dist<=7;dist++){
            if(s.distance<Math.pow(Math.max(0,(dist-1)*WorldLayout.PITCH-1200),2))break;
            for(int i=m.ix(x)-dist;i<=m.ix(x)+dist;i++)for(int j=m.iz(z)-dist;j<=m.iz(z)+dist;j++){
                if(Math.max(Math.abs(i-m.ix(x)),Math.abs(j-m.iz(z)))!=dist)continue;
                var d=m.cell(i,j);
                if(d.a()==0)continue;
                for(var p:d.lifts()){
                    int y=m.settings().y(p.layer())+1;
                    s.offer(p.layer()==0?"tower_lower":"tower_upper",p.x(),y,p.z()-13);
                    s.offer(p.wreck()?"scrapped_lift":p.powered()?"self_powered_lift":"external_lift",p.x()+6,y,p.z()+1);
                }
                for(int l=0;l<3;l++){
                    if(d.half(l)==0)continue;
                    int y=m.settings().y(l);
                    s.offer(CITIES[l],d.x(),y+1,d.z());
                    if(d.style(l)==WorldLayout.MEMORIAL&&s.keys.containsKey("memorial_rows")){
                        for(var slab:m.plan(d,l).fabric.memorials)
                            s.offer("memorial_rows",slab.x()+(slab.east()?0:16),y+1,slab.z()+(slab.east()?16:0));
                    }else if(d.style(l)>=12&&d.style(l)<WorldLayout.MEMORIAL)
                        s.offer(PRECINCTS[d.style(l)-12],d.x(),y+1,d.z());
                    if(d.devastated(l))s.offer("ruined_city",d.x(),y+1,d.z());
                    String underground=l==0?"undercity":l==1?"undercity_middle":"undercity_upper";
                    // Skip a dense plan when the full envelope including portals
                    // is farther away than the closest result already found.
                    double gap=Math.max(0,Math.hypot((double)x-d.x(),(double)z-d.z())-d.half(l)-48);
                    if(gap*gap<s.distance && (lots || courts || s.keys.containsKey("ward") || s.keys.containsKey(underground) || s.keys.containsKey("sinkhole") || s.keys.containsKey("ruptured_hall"))){
                        var plan=m.plan(d,l);
                        if(courts)for(var c:plan.fabric.courts)s.offer(COURTS[c.kind()],c.x(),y+1,c.z());
                        for(var e:plan.stairs)s.offer(underground,e.x()-26,y+1,e.z());
                        for(var room:plan.sheared)s.offer("ruptured_hall",room.x(),y-24,room.z());
                        for(var pit:plan.pits)s.offer("sinkhole",pit.x(),y+1,pit.z());
                        for(var q:plan.lots){
                            if(lots)s.lot(q);
                            if(!q.abandoned() && q.family()>=15)s.offer("ward",q.x(),y+1,q.z()+8);
                        }
                    }
                    if(d.water(l)){
                        for(int a=-4;a<=4;a++){
                            int u=d.bridge(l,a),v=(int)Math.round(d.bank(u,l));
                            if(Math.abs(u)<d.length(l)-25)s.offer("river_bridge",d.wx(u,v,l),y+1,d.wz(u,v,l));
                            u+=23;
                            v=(int)Math.round(d.main(u,l));
                            if(Math.abs(u)<=d.length(l)-16 && Math.abs(u-d.railOffset(l))>=32)s.offer("pipeline",d.wx(u,v,l),y+2,d.wz(u,v,l));
                        }
                    }
                    if(s.keys.containsKey(STATIONS[l]))for(int n=-16;n<=16;n++)if(IndustrialCity.hasStation(d,l,n)){
                        int v=n*40+22;
                        s.offer(STATIONS[l],d.wx(20+d.railOffset(l),v,l),y+31,d.wz(20+d.railOffset(l),v,l));
                    }
                }
            }
        }
        if(rural){
            int a=Math.floorDiv(x,WorldLayout.FIELD),b=Math.floorDiv(z,WorldLayout.FIELD);
            for(int i=a-16;i<=a+16;i++)for(int j=b-16;j<=b+16;j++)for(int l=0;l<3;l++){
                if(l==0&&s.keys.containsKey("frozen_lake")){
                    var q=m.basin(i,j);
                    if(q.width()>0)s.offer("frozen_lake",q.x(),q.level()+1,q.z());
                }
                var site=m.outpost(i,j,l);
                if(site!=null&&site.fallen()){
                    s.offer(site.type()==2?"fallen_tower":"fallen_poles",site.x(),site.y()+1,site.z());
                }
                if(site!=null)s.offer(Remnants.NAMES[site.type()],site.x(),site.y()+1,site.z());
            }
        }
        return s.hit;
    }
}
