package dev.hollowfrost.world.gen;

import dev.hollowfrost.world.layout.WorldLayout;
import dev.hollowfrost.world.layout.PosHash;
import net.minecraft.world.level.block.state.BlockState;
import static dev.hollowfrost.world.gen.Palette.*;
import static dev.hollowfrost.world.gen.IndustrialCity.*;

/** A continuous load-bearing core, with streets above and galleries slung beneath it. */
public final class UpperWorks {
    private UpperWorks(){}
    public static int depth(WorldLayout m,int x,int z,int layer){
        return depth(m,m.local(x,z),x,z,layer);
    }
    private static int depth(WorldLayout m,WorldLayout.District d,int x,int z,int layer){
        double relief=m.noise().value(x/68.,z/76.,862+layer);
        double seam=Math.abs(m.noise().value(x/115.,z/104.,838+layer));
        return 35+(int)Math.round(3*relief)+Math.max(0,8-(int)(seam*47));
    }
    public static BlockState material(WorldLayout m,int x,int z,int layer,int below){

        return panel(m.noise().hash(x>>2,below>>2,z>>2,821+layer),below);
    }
    private static BlockState panel(long key,int below){

        if(below>35 || below==6 || below==28)return CONCRETE_DARK;
        if(below==7 || below==29)return IRON;
        return (key&12)==0?CONCRETE_LIGHT:CONCRETE_GRAY;
    }
    static int relief(WorldLayout m,WorldLayout.District d,int layer,int x,int z){
        return m.relief(x,z,layer,d);
    }
    static void paint(ChunkContext c,WorldLayout.District d,int layer,int x,int y,int z,boolean city,double rim){
        var w=c.writer();var m=c.layout();
        int rise=city?0:m.relief(x,z,layer,d);
        int depth=Math.min(47,depth(m,d,x,z,layer));
        int top=y+rise;
        int bottom=Math.min(y-depth,top-32);
        w.set(x,top,z,city?CONCRETE_GRAY:rise>6?CONCRETE_LIGHT:SNOW_BLOCK);
        var keys=c.panels(layer,x,z);
        w.deepColumn(x,z,bottom,top-1,h->panel(keys[(top-h)>>2],top-h));
        if(depth>=43){
            w.set(x,bottom-1,z,depth>44?IRON:CONCRETE_DARK);
            if((m.noise().hash(x,z,942)&127)==0)w.set(x,bottom-2,z,LIGHT);
        }
        if(!city)return;

        if(rim<4){
            int chip=Math.clamp((int)((4-rim)*(1.4+m.noise().value(x/9.,z/8.,352))),0,8);
            w.fillAir(x,bottom-1,z,x,bottom+chip,z);
            if(rim<1.6 && (m.noise().hash(x,z,992)&15)==0)
                w.fill(x,bottom-2,z,x,bottom+chip,z,IRON_BARS);
            if(rim<2)w.set(x,y-9,z,RUST);
            double rib=m.noise().value(x/16.,z/16.,364+layer);
            if(Math.abs(rib)<.16 && rim<1.8)
                w.fill(x,bottom+chip,z,x,y-3,z,rib>0?IRON:RUST);
            if(rib<-.46 && rim<1.5){
                w.set(x,y-11,z,COPPER_OXIDIZED);
                w.set(x,y-12,z,COPPER_WEATHERED);
                if(Math.floorMod(m.noise().hash(x,z,354),21)==0)w.set(x,y-13,z,LIGHT);
            }
        }
    }
}
