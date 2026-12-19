package dev.hollowfrost.world.gen;

import dev.hollowfrost.world.layout.WorldLayout;
import dev.hollowfrost.world.layout.WorldLayout.Lot;
import dev.hollowfrost.world.layout.PosHash;
import static dev.hollowfrost.world.gen.Palette.*;
import static dev.hollowfrost.world.gen.IndustrialCity.*;
import static dev.hollowfrost.world.layout.WorldLayout.*;

public final class Outskirts {
    static void paint(ChunkContext c,int l){
        var m=c.layout();
        var d=m.local(c.minX(),c.minZ());
        if(d.water(l) && c.writer().intersects(d.x()-1030,d.z()-1030,d.x()+1030,d.z()+1030))channel(c,d,l,m.settings().y(l));
        var site=m.outpost(Math.floorDiv(c.minX(),FIELD),Math.floorDiv(c.minZ(),FIELD),l);
        if(site!=null && c.writer().intersects(site.x()-86,site.z()-86,site.x()+86,site.z()+86))
            Remnants.paint(c,site,l);
    }
    static void grade(ChunkContext c,int level,int x,int z,int ground){
        var m=c.layout();
        int y=m.settings().y(level);
        // Grade the approaches into the hillside, including the two entrance aprons.
        for(int u=c.minX();u<=c.maxX();u++)for(int v=c.minZ();v<=c.maxZ();v++){
            int dist=(int)Math.round(Math.hypot(u-x,v-z)*.92+2*m.noise().value(u/13.,v/16.,980));
            if(dist>40 || Math.abs(u-x)>42 || Math.abs(v-z)>42)continue;
            int old=level==0?c.sample(u,v).groundY():
                y+UpperWorks.relief(m,m.local(u,v),level,u,v);
            int delta=Math.max(0,dist-29);
            int h=ground+Math.clamp(old-ground,-delta,delta);
            c.writer().fillAir(u,h+1,v,u,Math.max(h+22,old+10),v);
            if(level>0 && h<old)c.writer().fill(u,h-32,v,u,old-29,v,CONCRETE_DARK);
            c.writer().fill(u,Math.min(old,h)-2,v,u,h,v,dist<15?CONCRETE_GRAY:SNOW_BLOCK);
        }
    }
    public static int bridgePeriod(District d){return 170+pick(d.seed()>>>4,65);}
    private static void channel(ChunkContext c,District d,int l,int y){
        var m=c.layout();var w=c.writer();
        int period=bridgePeriod(d),len=d.length(l);
        for(int x=c.minX();x<=c.maxX();x++)for(int z=c.minZ();z<=c.maxZ();z++){
            int u=d.along(x,z,l);
            if(Math.abs(u)>len+18)continue;
            int dx=d.across(x,z,l)-(int)Math.round(d.bank(u,l));
            if(dx< -36||dx>80)continue;
            int index=Math.floorDiv(u,period);
            int bay=u-d.bridge(l,index)+4;
            int span=pick(PosHash.hash(d.seed(),l,index,855),5)+14;
            bay+=4;
            int width=12+(int)Math.round(m.noise().value(x/89.,z/91.,995)*4);
            // Round the ends into pools. The retaining wall follows a continuous signed distance.
            int end=Math.max(0,Math.abs(u)-len+24);
            int bank=end==0?Math.abs(dx)-width:(int)Math.round(Math.hypot(dx,end)-width-5*Math.sin(Math.min(1,end/26.)*Math.PI));
            int ground=l==0?c.sample(x,z).groundY():y+m.relief(x,z,l,d);
            if(bank<=18){
                int h=y-6+Math.clamp(bank,0,6)+Math.clamp(ground-y,-Math.max(0,bank-6),Math.max(0,bank-6));
                w.fillAir(x,h+1,z,x,y+16,z);
                if(bank<=0){
                    w.set(x,y-10,z,CONCRETE_DARK);
                    w.fill(x,y-9,z,x,y-6,z,WATER);
                    int drop=Math.abs(Math.floorMod(u+8,16)-8);
                    if(drop<8){
                        w.set(x,y-5,z,WATER.setValue(net.minecraft.world.level.block.LiquidBlock.LEVEL,drop));
                        if(drop==0 && dx==0)w.markFluid(x,y-5,z);
                    }
                    if(drop==0 && bank==-3)w.set(x,y-7,z,LIGHT);
                }else{
                    w.fill(x,Math.min(h,ground)-5,z,x,h,z,bank<=7?CONCRETE_LIGHT:SNOW_BLOCK);
                    if(bank==7 && bay>18 && bay<52)w.fill(x,y+1,z,x,y+3,z,CONCRETE_DARK);
                }
            }
            if(Math.abs(dx)<=34 && bay>=0 && bay<=span && Math.abs(u)<len-25){
                w.set(x,y,z,Math.abs(dx)>28?CONCRETE_LIGHT:IRON);
                w.fillAir(x,y+1,z,x,y+5,z);
                int arch=y-2-Math.min(7,dx*dx/78);
                if(bay<=2||bay>=span-2)w.fill(x,arch,z,x,y-1,z,CONCRETE_GRAY);
                else w.set(x,y-1,z,IRON);
                if(Math.abs(dx)==22 && (bay<=2||bay>=span-2))w.fill(x,y-10,z,x,y-1,z,RUST);
                if(bay==1||bay==span-1){
                    int rise=Math.max(0,11-dx*dx/54);
                    w.set(x,y+rise,z,RUST);
                    if(dx%6==0&&rise>1)w.fill(x,y+1,z,x,y+rise-1,z,IRON_BARS);
                    if(dx%12==0)w.set(x,y+rise+1,z,LIGHT);
                }
                if(bay==0 || bay==span)w.set(x,y+1,z,StackRoads.fence(!d.east(l)));
            }
            if(Math.abs(u)>len-16 || Math.abs(u-d.railOffset(l))<32 || (bay>=-7 && bay<=span+7))continue;
            int v=d.across(x,z,l)-(int)Math.round(d.main(u,l));
            if(Math.abs(v)>7)continue;
            w.fillAir(x,y+1,z,x,y+22,z);
            w.fill(x,Math.min(ground,y)-3,z,x,y,z,CONCRETE_GRAY);
            boolean ring=Math.floorMod(u,13)<=1 || bay==span+8 || bay==-8;
            for(int dy=0;dy<=12;dy++){
                int r=v*v+(dy-6)*(dy-6);
                if(r>=(ring?49:39) || r<25)continue;
                if(bay>=58 && bay<=65 && dy>=2 && dy<=8 && v<0)continue;
                w.set(x,y+dy,z,ring?IRON:bay<75?RUST:COPPER_OXIDIZED);
            }
            if(Math.abs(v)<=4)w.set(x,y+1,z,CONCRETE_LIGHT);
            if(Math.abs(v)<=2)w.fillAir(x,y+2,z,x,y+7,z);
            if(v==0 && bay%16==0)w.set(x,y+10,z,LIGHT);
            if(Math.abs(v)==5 && ring)w.fill(x,y,z,x,y+3,z,CONCRETE_DARK);
        }
    }
}
