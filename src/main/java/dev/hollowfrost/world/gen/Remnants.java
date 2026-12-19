package dev.hollowfrost.world.gen;

import dev.hollowfrost.ModLootTables;
import dev.hollowfrost.world.layout.*;
import dev.hollowfrost.world.layout.WorldLayout.*;
import net.minecraft.core.Direction;
import static dev.hollowfrost.world.gen.Palette.*;
import static dev.hollowfrost.world.gen.IndustrialCity.*;
import static dev.hollowfrost.world.layout.WorldLayout.pick;

public final class Remnants {
    public static final String[] NAMES="village wreckage lattice_tower road_fragment poles crater slanted_ruin small_piers stelae factory_ruin".split(" ");
    public static void paint(ChunkContext c,Outpost p,int l){
        int x=p.x(),y=p.y(),z=p.z(),t=p.type();
        var w=c.writer();long key=p.seed();
        if(t==0){village(c,p,l);return;}
        if(t==3||t==4){highway(c,p,l);return;}
        if(t==5){
            for(int a=c.minX();a<=c.maxX();a++)for(int b=c.minZ();b<=c.maxZ();b++){
                double r=Math.hypot(a-x,(b-z)*1.26)+c.layout().noise().value(a/20.,b/18.,781)*4;
                if(r>35)continue;
                int old=ground(c,a,b,l),top=Math.max(c.layout().settings().y(l)-10,old-(int)(8*NoiseField.smoothstep(0,30,35-r)));
                w.fillAir(a,top+1,b,a,old+3,b);
                w.set(a,top,b,r<9?PACKED_ICE:r<20?CONCRETE_DARK:SNOW_BLOCK);
                if(l>0)w.fill(a,top-32,b,a,top-28,b,CONCRETE_GRAY);
            }
            return;
        }
        Outskirts.grade(c,l,x,z,y);
        int height=30+pick(key>>>18,43);
        if(t==6 || t==9){
            var lot=new Lot(x,z,y,l,t==6?9:18,height,key,true);
            if(t==6)Fracture.draw(w,lot);
            else Architecture.build(w,new Lot(x,z,y,l,18,Math.max(52,height),key,false));
        }else if(t==2){
            LatticeTower.paint(c,p,l);
        }else{
            double theta=(key&255)*.02454;
            int count=t==1?13:t==8?3:5;
            for(int i=0;i<count;i++){
                int u=(int)((i-(count-1)*.5)*46/count);
                int a=x+(int)(u*Math.cos(theta)),b=z+(int)(u*Math.sin(theta));
                int h=t==1?2+pick(PosHash.hash(key,i,1,202),10):t==7?10+i*3:height/(1+Math.abs(i-1));
                if(t==1)b+=pick(PosHash.hash(key,i,2,913),17)-8;
                w.fill(a-2,y,b-2,a+2,y+h,b+2,t==8?CONCRETE_WHITE:CONCRETE_GRAY);
                w.fill(a-3,y+h,b-3,a+3,y+h+1,b+3,t==1?RUST:IRON);
                w.fill(a-2,y+h+2,b-2,a+2,y+h+2,b+2,SNOW_BLOCK);
                w.fill(a,y+h+3,b,a,y+h+6,b,IRON_BARS);
                if(t==8)w.set(a,y+h-3,b-2,LIGHT);
            }
        }
    }
    static int ground(ChunkContext c,int x,int z,int l){
        return l==0?c.sample(x,z).groundY():c.layout().settings().y(l)+c.layout().relief(x,z,l,c.layout().local(x,z));
    }
    private static void highway(ChunkContext c,Outpost p,int l){
        double theta=(p.seed()&511)*.01227,cos=Math.cos(theta),sin=Math.sin(theta);
        var w=c.writer();
        for(int x=c.minX();x<=c.maxX();x++)for(int z=c.minZ();z<=c.maxZ();z++){
            int a=x-p.x(),b=z-p.z();
            double u=a*cos+b*sin,v=b*cos-a*sin-4*Math.sin(u/24);
            if(Math.abs(u)>74||Math.abs(v)>11)continue;
            int y=ground(c,x,z,l);
            if(Math.abs(v)<=5 && (p.type()==3||u<12)){
                w.fillAir(x,y+1,z,x,Math.max(y+3,p.y()+14),z);
                w.set(x,y,z,Math.abs(v)<.75 && (int)u%12<5?CONCRETE_LIGHT:CONCRETE_DARK);
            }
        }
        new LineRuins(c,p,l,cos,sin).paint();
    }
    private static final int[][][] LAYOUTS={
        {{-45,-18},{-15,-18},{15,-18},{45,-18},{-30,17},{0,17},{30,17}},
        {{0,-42},{34,-27},{42,6},{24,35},{-10,42},{-40,18},{-36,-22}},
        {{-46,-32},{-16,-32},{-46,3},{9,12},{38,12},{26,42}},
        {{-45,12},{-16,12},{13,12},{42,12},{-45,-18},{-45,42}},
        {{-47,-35},{-19,-23},{9,-9},{37,2},{16,27},{-16,22},{-46,4}}
    };
    private static void village(ChunkContext c,Outpost p,int l){
        int[][] points=LAYOUTS[p.scheme()];
        double t=(p.seed()&255)*.02454;
        // Link each entrance to the nearest older house. The first route joins the village square.
        int[] xx=new int[points.length],zz=new int[points.length];
        for(int i=0;i<points.length;i++){
            int[] q=points[i];
            xx[i]=p.x()+(int)Math.round(q[0]*Math.cos(t)-q[1]*Math.sin(t));
            zz[i]=p.z()+(int)Math.round(q[1]*Math.cos(t)+q[0]*Math.sin(t))-10;
            int bx=p.x(),bz=p.z();
            double best=Double.MAX_VALUE;
            for(int j=0;j<i;j++){
                double len=Math.hypot(xx[i]-xx[j],zz[i]-zz[j]);
                if(len<best){best=len;bx=xx[j];bz=zz[j];}
            }
            var path=new CityPlan.Passage(new CityPlan.Point(xx[i],zz[i]),new CityPlan.Point(bx,bz),2);
            for(int x=c.minX();x<=c.maxX();x++)for(int z=c.minZ();z<=c.maxZ();z++){
                double width=path.distance(x,z);
                if(width>2.8)continue;
                int h=ground(c,x,z,l);
                c.writer().fillAir(x,h+1,z,x,h+3,z);
                c.writer().set(x,h,z,width>2?CONCRETE_LIGHT:p.theme()==1?SPRUCE_PLANKS:CONCRETE_DARK);
                if(width>2 && pick(PosHash.hash(p.seed(),x,z,644),84)==0){
                    c.writer().fill(x,h+1,z,x,h+5,z,IRON_BARS);
                    c.writer().set(x,h+6,z,LIGHT);
                }
            }
        }
        for(int i=0;i<points.length;i++){
            int[] q=points[i];
            int x=p.x()+(int)Math.round(q[0]*Math.cos(t)-q[1]*Math.sin(t));
            int z=p.z()+(int)Math.round(q[1]*Math.cos(t)+q[0]*Math.sin(t));
            if(!c.writer().intersects(x-13,z-13,x+13,z+13))continue;
            long key=PosHash.hash(p.seed(),i,0,284);
            int kind=Math.floorMod(i*3+pick(p.seed()>>>23,10),10);
            house(c,x,ground(c,x,z,l),z,kind,p.theme(),key);
        }
    }
    private static void house(ChunkContext c,int x,int y,int z,int k,int style,long seed){
        var w=c.writer();
        var wall=style==1?SPRUCE_PLANKS:style==0?CONCRETE_GRAY:CONCRETE_LIGHT;
        var trim=style==1?SPRUCE_LOG:style==0?RUST:IRON;
        int a=new int[]{6,9,5,8,4,7,9,5,8,7}[k],b=new int[]{8,5,5,7,4,9,6,7,5,6}[k];
        int h=new int[]{7,6,14,8,17,9,6,10,8,6}[k];
        w.fillAir(x-a,y+1,z-b,x+a,y+h+7,z+b);
        w.fill(x-a,y-10,z-b,x+a,y,z+b,CONCRETE_DARK);
        if(k!=4&&k!=6){
            w.walls(x-a,y,z-b,x+a,y+h,z+b,wall);
            for(int i=-a+2;i<a-1;i+=4)for(int side:new int[]{-b,b})
                w.fill(x+i,y+2,z+side,x+i+1,y+4,z+side,TINTED_GLASS);
        }
        for(int i:new int[]{-a,a})for(int j:new int[]{-b,b})w.fill(x+i,y,z+j,x+i,y+h,z+j,trim);
        for(int i=-a;i<=a;i++){
            int e=y+h+(style==1||k==0||k==5?(a-Math.abs(i))/2:0);
            w.fill(x+i,e,z-b,x+i,e,z+b,trim);
            for(int j=-b;j<=b;j++){
                int snow=pick(PosHash.hash(seed,i/3,j/3,666),8);
                if(snow>=5)w.set(x+i,e+1,z+j,SNOW_BLOCK);
                else if(snow>0)w.snowLayer(x+i,e+1,z+j,snow);
                else w.set(x+i,e,z+j,CONCRETE_DARK);
            }
            if(e>y+h)for(int edge:new int[]{-b,b})w.fill(x+i,y+h,z+edge,x+i,e,z+edge,wall);
            if(i%4==0)w.set(x+i,e,z-b-1,trim);
        }
        switch(k){
            case 0 -> w.fill(x-a,y+1,z,x-2,y+5,z,wall); // vacant shell
            case 1 -> w.fillAir(x-5,y+1,z-b,x+4,y+5,z-b); // garage
            case 2 -> w.fill(x,y+h,z,x,y+h+13,z,IRON_BARS); // radio
            case 3 -> w.fill(x+3,y,z,x+5,y+h+8,z+2,RUST); // kiln
            case 4 -> w.fill(x-5,y+h-4,z-5,x+5,y+h,z+5,COPPER_WEATHERED); // water tower
            case 5 -> w.fill(x-5,y+2,z+4,x+5,y+4,z+5,COPPER_OXIDIZED); // pump
            case 6 -> w.fill(x-8,y+1,z+3,x+8,y+1,z+4,SPRUCE_PLANKS); // open halt
            case 7 -> w.fill(x-3,y+h-3,z-b,x+3,y+h-1,z-b,GLASS); // watch office
            case 8 -> {for(int i=-6;i<=6;i+=4)w.fill(x+i,y+1,z+1,x+i+2,y+3,z+4,SPRUCE_PLANKS);}
            default -> w.fill(x-5,y+h+1,z,x+5,y+h+5,z+1,IRON_BARS); // switchyard
        }
        if(k!=4 && k!=6){
            w.fill(x-3,y+5,z-b-2,x+3,y+5,z-b-1,trim);
            for(int sign:new int[]{-1,1})w.fill(x+sign*3,y-1,z-b-2,x+sign*3,y+4,z-b-2,trim);
            if((seed&4)!=0)w.set(x,y+4,z-b-1,LIGHT);
            if((seed&2)!=0){
                int cap=y+h+4+pick(seed>>>18,7);
                w.fill(x-a+1,y+h,z+b-2,x-a+2,cap,z+b-1,RUST);
                w.fill(x-a,cap,z+b-3,x-a+3,cap,z+b,IRON);
            }
            if(style==2 || k==8)for(int u=-a;u<=a;u+=4)
                w.fill(x+u,y,z+b+1,x+u,y+h+1,z+b+1,IRON);
            if(k==5||k==1||style==0){
                w.fill(x-a-1,y+h+1,z-b+1,x-a-1,y+h+2,z+b-1,COPPER_OXIDIZED);
                w.fill(x-a-1,y,z-b+1,x-a-1,y+h+2,z-b+1,IRON);
            }
        }
        w.fillAir(x-1,y+1,z-b-2,x+1,y+3,z-b+1);
        if((seed&1)==0)w.fillAir(x+2,y+h-3,z+1,x+a,y+h+6,z+b);
        if(pick(seed>>>9,7)==0)w.chest(x-2,y+1,z-2,Direction.EAST,ModLootTables.WILDERNESS_CACHE,seed);
    }
}
