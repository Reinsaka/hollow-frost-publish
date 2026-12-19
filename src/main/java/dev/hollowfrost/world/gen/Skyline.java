package dev.hollowfrost.world.gen;

import dev.hollowfrost.world.layout.PosHash;
import dev.hollowfrost.world.layout.WorldLayout.Lot;
import net.minecraft.world.level.block.state.BlockState;
import static dev.hollowfrost.world.gen.Palette.*;
import static dev.hollowfrost.world.gen.IndustrialCity.*;
import static dev.hollowfrost.world.layout.WorldLayout.pick;

/** The street is a section through several generations of public works. */
final class Skyline {
    private static final BlockState PIPE=LiftWorks.state("create:industrial_iron_block");
    private static final BlockState COLD=LiftWorks.state("create:cut_asurine_bricks");
    private static final BlockState RIM=LiftWorks.state("create:cut_deepslate_bricks");
    private static final BlockState SASH=LiftWorks.state("create:industrial_iron_window");
    private Skyline(){}
    static void crossSection(ChunkContext c,int axis,int i,int u,boolean east,int y,long seed){
        var w=c.writer();
        int bay=Math.floorMod(u,32), span=Math.floorDiv(u+64,128);
        int k=Math.floorMod(u+64,128);
        int h=(east?34:52)+pick(PosHash.hash(seed,span,4,441),3)*7;
        int depth=15+pick(PosHash.hash(seed,span,0,818),4);
        for(int a=-29;a<=29;a++){
            int x=east?i:axis+a,z=east?axis+a:i;
            if(!w.contains(x,z))continue;
            if(a>=-23 && a<=-17){
                // Exposed return mains, elbow bands, supports, snow caught on the upper arc.
                int width=Math.abs(a+20);
                int r=bay<2?3:2;
                if(width<=r) {
                    int edge=width==r?1:2;
                    w.fill(x,y+10-edge,z,x,y+10+edge,z,bay<2?IRON:bay==2?DEEPSLATE_TILE:RUST);
                    if(bay!=4 && width<2)w.snowLayer(x,y+11+edge,z,2);
                }
                if(bay<3)w.fill(x,y+6,z,x,y+7,z,STONE_BRICK);
                if(bay<3 && (a==-22||a==-18))w.fill(x,y+1,z,x,y+6,z,CONCRETE_DARK);
                if(bay==1&&a==-20)w.set(x,y+5,z,LIGHT);
            }
            if(a==17||a==20) {
                w.set(x,y+5,z,bay%8==0?IRON:COPPER_WEATHERED);
                if(bay==0)w.fill(x,y+1,z,x,y+4,z,IRON_BARS);
            }
            // Portal frames carrying a second, enclosed cross-street.
            if(k<8){
                int r=Math.abs(a);
                if(r>=24 && r<=27){
                    w.fill(x,y+1,z,x,y+h+5,z,k==0||k==7?RIM:CONCRETE_GRAY);
                    if(k==0&&r==25)w.fill(x,y+4,z,x,y+h-2,z,COLD);
                }
                if(k==0||k==7){
                    int arch=Math.max(0,r-13);
                    w.fill(x,y+h-3-arch,z,x,y+h,z,IRON);
                    if(r>13)w.set(x,y+h-4-arch,z,RUST);
                    w.fill(x,y+h+1,z,x,y+h+4,z,r%4==0?IRON:SASH);
                    if(a%12==0)w.set(x,y+h-4,z,LIGHT);
                }
                w.set(x,y+h,z,CONCRETE_GRAY);
                w.set(x,y+h+5,z,STONE_BRICK);
                w.snowLayer(x,y+h+6,z,2);
            }
            if(k>=12 && k<16 && a>=-29&&a<=-15){
                w.fill(x,y+depth,z,x,y+depth+1,z,k==12?IRON:RUST);
                if(k==12 || k==15)w.set(x,y+depth+2,z,IRON_BARS);
                if(a==-15 && k==14)w.fill(x,y+9,z,x,y+depth,z,CHAIN);
            }
            if(a==25&&bay==10){
                w.fill(x,y+1,z,x,y+16,z,IRON);
                w.set(x,y+17,z,LIGHT);
            }
            if(a==-15&&bay==10){
                w.fill(x,y+1,z,x,y+14,z,IRON);
                w.set(x,y+15,z,LIGHT);
            }
            if((a==25||a==-15)&&bay!=10)
                w.set(x,y+13-Math.min(4,Math.abs(bay-10)/3),z,CONCRETE_DARK);
            if((a<-23||a>22)&&pick(PosHash.hash(seed,a,u,619),43)==0)w.rubble(x,y+1,z,PosHash.hash(seed,a,u,155));
        }
    }
    static void facade(ChunkWriter w,Lot l,int roof){
        int x=l.x(),y=l.y(),z=l.z();
        long seed=l.seed();
        int side=(seed&4)==0?-1:1;
        int b=side*24;
        for(int sign:new int[]{-1,1}) {
            int edge=x+sign*24;
            if(!w.intersects(edge-4,z-21,edge+4,z+21))continue;
            for(int c=-18;c<=18;c+=9){
                int height=roof-pick(PosHash.hash(seed,sign,c,33),6);
                w.fill(edge,y+1,z+c-1,edge,y+height,z+c+1,sign==side?RIM:CONCRETE_LIGHT);
                if(c==9||c==-9){
                    w.fill(edge+sign,y+1,z+c-1,edge+sign*2,y+height,z+c+1,RUST);
                    for(int m=4;m<height;m+=9)w.fill(edge+sign,y+m,z+c-2,edge+sign*3,y+m,z+c+2,IRON);
                }
            }
            for(int floor=7;floor<roof-2;floor+=14){
                w.fill(edge,y+floor,z-21,edge+sign,y+floor,z+21,CONCRETE_GRAY);
                for(int c=-19;c<=18;c+=7)w.fill(edge,y+floor+1,z+c,edge+sign,y+floor+1,z+c+4,SNOW_BLOCK);
            }
            for(int level=11;level<roof-4;level+=21){
                w.fill(edge+sign*3,y+level,z-20,edge+sign*3,y+level+1,z+20,PIPE);
                for(int c=-19;c<=19;c+=6){
                    w.fill(edge+sign*2,y+level-1,z+c,edge+sign*4,y+level+2,z+c,RIM);
                    w.set(edge+sign*3,y+level+3,z+c,SNOW_BLOCK);
                }
            }
        }
        // Vents and an offset doghouse leave an uneven roofline among the snow drifts.
        int a=x+(b<0?12:-17);
        w.fill(a,y+roof+1,z-18,a+5,y+roof+3,z-10,IRON);
        for(int j=-17;j<=-11;j+=2)w.fill(a,y+roof+3,z+j,a+5,y+roof+3,z+j,RIM);
        w.fill(a,y+roof+4,z-18,a+5,y+roof+4,z-12,SNOW_BLOCK);
        if(l.family()==4)return;
        for(int c=-18;c<=18;c+=12){
            int level=y+roof;
            w.fill(x+c,level,z-21,x+c,level+4,z-21,IRON_BARS);
            w.fill(x+c,level+2,z-21,x+c+2,level+2,z-21,IRON_BARS);
        }
    }
}
