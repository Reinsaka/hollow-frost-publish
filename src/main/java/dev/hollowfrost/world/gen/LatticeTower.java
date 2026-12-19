package dev.hollowfrost.world.gen;

import dev.hollowfrost.world.layout.PosHash;
import dev.hollowfrost.world.layout.WorldLayout.Outpost;
import net.minecraft.world.level.block.Blocks;
import static dev.hollowfrost.world.gen.IndustrialCity.*;
import static dev.hollowfrost.world.gen.Palette.*;
import static dev.hollowfrost.world.layout.WorldLayout.pick;

/** Four battered lattice legs, arched ties and a tapering broadcast lantern. */
final class LatticeTower {
    private static final int[] SIGNS={-1,1};
    static void paint(ChunkContext c,Outpost p,int l){
        var w=c.writer();
        int x=p.x(),z=p.z(),y=p.y(),crown=98+pick(p.seed()>>>12,24);
        boolean broken=p.fallen();
        if(broken)fall(c,p,l);
        if(!w.intersects(x-26,z-26,x+26,z+26))return;
        for(int a:SIGNS)for(int b:SIGNS){
            w.fill(x+a*21-4,y-12,z+b*21-4,x+a*21+4,y+2,z+b*21+4,CONCRETE_DARK);
            w.fill(x+a*21-3,y+3,z+b*21-3,x+a*21+3,y+4,z+b*21+3,IRON);
        }
        for(int h=4;h<=crown;h++){
            if(broken&&h>44)break;
            int r=radius(h,crown);
            int inner=h<25?5:h<49?4:2;
            for(int a:SIGNS)for(int b:SIGNS){
                if(broken && h>29+pick(PosHash.hash(p.seed(),a,b,77),15))continue;
                int ax=x+a*r,bz=z+b*r;
                int k=Math.abs(Math.floorMod(h,2*inner)-inner);
                // Paired rails around a hollow inclined leg with alternating diagonal straps.
                for(int i:new int[]{0,inner}){
                    w.set(ax-a*i,y+h,bz,IRON);
                    w.set(ax,y+h,bz-b*i,IRON);
                    w.set(ax-a*inner,y+h,bz-b*i,RUST);
                    w.set(ax-a*i,y+h,bz-b*inner,RUST);
                }
                w.set(ax-a*k,y+h,bz,RUST); w.set(ax,y+h,bz-b*k,RUST);
                w.set(ax-a*(inner-k),y+h,bz,IRON); w.set(ax,y+h,bz-b*(inner-k),IRON);
                if(h%inner==0){
                    w.fill(ax-a*inner,y+h,bz,ax,y+h,bz,IRON);
                    w.fill(ax,y+h,bz-b*inner,ax,y+h,bz,IRON);
                }
            }
            if(h>=47){
                int span=12, j=(h-47)%span;
                int bar=(int)Math.round((r-1)*(1-j*2.0/span));
                for(int a:SIGNS){
                    if(j==0 || j==1){
                        w.fill(x-r,y+h,z+a*r,x+r,y+h,z+a*r,j==0?RUST:IRON);
                        w.fill(x+a*r,y+h,z-r,x+a*r,y+h,z+r,j==0?RUST:IRON);
                    }
                    for(int b:SIGNS){
                        w.set(x+b*bar,y+h,z+a*r,RUST);
                        w.set(x+a*r,y+h,z+b*bar,RUST);
                    }
                    w.set(x+a,y+h,z, h%4==0?IRON:COPPER_WEATHERED);
                }
                w.set(x,y+h,z,h%12==3?LIGHT:CONCRETE_DARK);
            }
        }
        for(int u=-16;u<=16;u++){
            int h=6+(int)Math.round(13*Math.sqrt(1-u*u/256.));
            for(int side:SIGNS){
                int r=side*radius(h,crown);
                for(int v=h;v<=22;v++){
                    int d=side*radius(v,crown);
                    if(v<=h+1 || (u+v)%5==0 || (u-v)%5==0){
                        w.set(x+u,y+v,z+d,v==h?IRON:RUST);
                        w.set(x+d,y+v,z+u,v==h?IRON:RUST);
                    }
                    if(v==h){
                        w.set(x+u,y+h,z+r-side,IRON);w.set(x+r-side,y+h,z+u,IRON);
                    }
                }
            }
        }
        deck(c,p,23,18,broken);
        if(broken)return;
        deck(c,p,47,13,false);
        deck(c,p,crown,8,false);
        for(int h=1;h<=28;h++){
            int r=h<7?3:h<16?1:0;
            for(int sign:SIGNS){
                w.set(x+sign*r,y+crown+h,z,h%3==0?RUST:IRON);
                w.set(x,y+crown+h,z+sign*r,IRON);
            }
            if(h==9||h==15||h==21){
                int d=h==9?6:4;
                w.fill(x-d,y+crown+h,z,x+d,y+crown+h,z,RUST);
                w.fill(x,y+crown+h,z-d,x,y+crown+h,z+d,RUST);
                for(int a:SIGNS)w.fill(x+a*d,y+crown+h-1,z,x+a*d,y+crown+h+2,z,IRON_BARS);
            }
        }
        w.set(x,y+crown+29,z,Blocks.REDSTONE_BLOCK.defaultBlockState());
        w.set(x,y+crown+30,z,Blocks.LIGHTNING_ROD.defaultBlockState());
    }
    private static int radius(int h,int crown){
        return h<=23?23-(h+1)/3:h<=47?15-(h-23)/4:
            4+(int)Math.round(5*Math.pow((crown-h)/(double)(crown-47),1.65));
    }
    private static void deck(ChunkContext c,Outpost p,int h,int r,boolean torn){
        var w=c.writer();int y=p.y()+h;
        for(int x=c.minX();x<=c.maxX();x++)for(int z=c.minZ();z<=c.maxZ();z++){
            int a=Math.abs(x-p.x()),b=Math.abs(z-p.z()),u=Math.max(a,b),v=Math.min(a,b);
            if(u>r||u<r-5||u+v>2*r-2)continue;
            if(torn && x-p.x()>4+Math.sin((z-p.z())*.31)*4)continue;
            w.set(x,y-1,z,RUST);w.set(x,y,z,IRON);
            if(u==r||u+v==2*r-2)w.set(x,y+1,z,IRON_BARS);
            if(u==r-1||u==r-5){
                w.fill(x,y+1,z,x,y+3,z,v%4==0?IRON:TINTED_GLASS);
                if(v%4==0)w.set(x,y-2,z,v%8==0?LIGHT:IRON);
            }
            w.set(x,y+4,z,u==r?RUST:IRON);
            if(((x*17+z*7)&3)!=0)w.snowLayer(x,y+5,z,2);
        }
    }
    private static void fall(ChunkContext c,Outpost p,int l){
        var w=c.writer();int side=pick(p.seed()>>>19,4);
        for(int x=c.minX();x<=c.maxX();x++)for(int z=c.minZ();z<=c.maxZ();z++){
            int a=x-p.x(),b=z-p.z();
            int u=((side&1)==0?a:b)*(side<2?1:-1);
            int v=(side&1)==0?b:a;
            if(u<21||u>80||Math.abs(v)>15)continue;
            v-=(u-23)/9;
            int r=8-(u-21)/12;
            int ground=Remnants.ground(c,x,z,l);
            int floor=(int)Math.round(p.y()+Math.max(0,44-u)*.46+
                (ground-p.y())*Math.clamp((u-31)/14.,0.,1.));
            if(Math.abs(v)>r+3 || u<26+v/2)continue;
            if(u>65&&u<70&&v>0)continue;
            int brace=(int)Math.round((Math.abs(u%14-7)/3.5-1)*r);
            if(Math.abs(v)==r){
                w.set(x,floor,z,RUST);w.set(x,floor+2*r,z,IRON);
                w.set(x,floor+r+brace,z,IRON);w.set(x,floor+r-brace,z,RUST);
                if(u%7==0)w.fill(x,floor,z,x,floor+2*r,z,IRON);
            }
            if(Math.abs(v)==Math.abs(brace)||u%7==0){
                w.set(x,floor,z,RUST);w.set(x,floor+2*r,z,RUST);
                if(v<3)w.snowLayer(x,floor+2*r+1,z,2);
            }
            if(u>=56&&u<=59){
                w.fill(x,floor-1,z,x,floor+2*r+2,z,u==56||u==59?IRON:TINTED_GLASS);
                w.snowLayer(x,floor+2*r+3,z,3);
            }
            if(u>46 && (PosHash.hash(p.seed(),x,z,918)&15)==0)w.set(x,ground+1,z,RUST);
        }
    }
}
