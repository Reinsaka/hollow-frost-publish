package dev.hollowfrost.world.gen;

import dev.hollowfrost.world.layout.WorldLayout.Lot;
import dev.hollowfrost.world.layout.WorldLayout.Rng;
import static dev.hollowfrost.world.gen.Palette.*;
import static dev.hollowfrost.world.gen.IndustrialCity.*;

/** Inverse-map a torn box frame. Tilt is measured from vertical, around a seeded horizontal axis. */
final class Fracture {
    static void draw(ChunkWriter w,Lot lot){
        var rng=new Rng(lot.seed());
        double az=rng.nextDouble()*Math.PI*2, tilt=Math.toRadians(7+61*rng.nextDouble());
        double cos=Math.cos(az),sin=Math.sin(az),ct=Math.cos(tilt),st=Math.sin(tilt);
        int depth=7+rng.nextInt(9),width=7+rng.nextInt(5);
        int length=Math.min(lot.height(),(int)(30/st));
        int height=(int)Math.min(lot.height(),length*ct+width*st+2);
        var pos=w.chunk().getPos();
        var mat=lot.layer()==2?CONCRETE_WHITE:lot.layer()==0?CONCRETE_DARK:CONCRETE_GRAY;
        int period=6+rng.nextInt(5);
        int form=Math.floorMod(lot.family()+rng.nextInt(5),5);
        int split=6+rng.nextInt(7);
        var edge=lot.layer()==0?RUST:lot.layer()==1?IRON:CONCRETE_LIGHT;
        for(int x=pos.getMinBlockX();x<=pos.getMaxBlockX();x++)
        for(int z=pos.getMinBlockZ();z<=pos.getMaxBlockZ();z++){
            int dx=x-lot.x(),dz=z-lot.z();
            double a=dx*cos+dz*sin,b=dz*cos-dx*sin;
            if(a*a+b*b>29*29)continue;
            int rubble=(int)((Math.sin(b*.46)+Math.cos(a*.36)+2)*1.65-Math.abs(a+10)/8);
            if(Math.abs(b)<depth+5 && rubble>0){
                w.fill(x,lot.y(),z,x,lot.y()+rubble,z,mat);
                w.set(x,lot.y()+rubble+1,z,(dx+dz)%5==0?RUST:SNOW_BLOCK);
            }
            if(Math.abs(b)>depth)continue;
            for(int y=0;y<=height;y++){
                double local=(a+11)*ct-y*st,up=(a+11)*st+y*ct;
                if(Math.abs(local)>width || up<0 || up>length-5+b*.47+4*Math.sin(local*.51)+3*Math.sin(b*.85))continue;
                int h=(int)up%period;
                boolean side=Math.abs(b)>depth-1.6,end=Math.abs(local)>width-1.6;
                double ring=Math.hypot(local/width,b/depth);
                if(form==1){
                    // A torn condenser, with two missing shell sectors.
                    if(ring>.99 || ring<.72 || (b>2&&local>1&&up>9))continue;
                    w.set(x,lot.y()+y,z,h<=1?edge:lot.layer()==2?CONCRETE_LIGHT:COPPER_OXIDIZED);
                }else if(form==2){
                    // A skeletal crane truss retains cross-braces but no slabs.
                    if((end&&side) || (side||end) && (h==1||Math.abs(Math.abs(local)-h)<1.15))
                        w.set(x,lot.y()+y,z,h==1?IRON:RUST);
                }else if(form==3 && up>split && local<2 && b> -3){
                    if(h==0 && local> -4)w.set(x,lot.y()+y,z,IRON_BARS);
                }else if(form==4 && !side && !end && Math.abs(b)>4 && up>split)continue;
                else if(h<2)w.set(x,lot.y()+y,z,h==1?mat:edge);
                else if(side&&end || (side||end)&&h==period-1)w.set(x,lot.y()+y,z,IRON);
                else if((side||end) && (Math.floorMod((int)(local+b),7)<2 || h==2))w.set(x,lot.y()+y,z,mat);
                else if((side||end) && h==4 && Math.floorMod(dx+dz,5)==1)w.set(x,lot.y()+y,z,IRON_BARS);
            }
            for(int i=height;i>=2;i--){
                var cap=w.get(x,lot.y()+i,z);
                if(cap.isAir()||cap==SNOW_BLOCK)continue;
                if(cap!=IRON_BARS && Math.sin(b*.3+a*.12)>.12)w.snowLayer(x,lot.y()+i+1,z,2);
                break;
            }
        }
        remnantSteps(w,lot,Math.min(height,split+3));
    }

    // A stair spine left standing after the tilted shell tore off its landing.
    private static void remnantSteps(ChunkWriter w,Lot l,int length){
        if(!w.intersects(l.x()-8,l.z()-18,l.x()+8,l.z()+18))return;
        int sign=(l.seed()&1)==0?1:-1;
        int y=l.y(),z=l.z()-sign*17,x=l.x();
        var wear=new dev.hollowfrost.world.layout.StairWear(l.seed()^431L,length,5,2,length-1,4,false);
        var stairs=net.minecraft.world.level.block.Blocks.STONE_BRICK_STAIRS.defaultBlockState()
            .setValue(net.minecraft.world.level.block.StairBlock.FACING,sign>0?
                net.minecraft.core.Direction.SOUTH:net.minecraft.core.Direction.NORTH);
        for(int i=1;i<=length;i++)for(int j=-2;j<=2;j++){
            int a=x+j,b=z+i*sign,h=y+i;
            if(!w.contains(a,b))continue;
            w.fillAir(a,h,b,a,h+3,b);
            if(wear.at(i,j+2)==2)continue;
            if(Math.abs(j)==2 && (i==length||i==5))w.fill(a,y,b,a,h-1,b,RUST);
            w.set(a,h-1,b,j==2?RUST:CONCRETE_GRAY);
            w.set(a,h,b,wear.at(i,j+2)==1?STONE_BRICK_SLAB:stairs);
            if(j==2 && i%5<3)w.set(a+1,h+1,b,IRON_BARS);
        }
        int end=z+sign*(length+1);
        w.fill(x-3,y+length,end,x+2,y+length,end+sign*2,IRON);
        w.fillAir(x-2,y+length+1,end,x+2,y+length+3,end+sign*2);
    }
}
