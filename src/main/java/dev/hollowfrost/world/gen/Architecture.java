package dev.hollowfrost.world.gen;

import dev.hollowfrost.ModLootTables;
import dev.hollowfrost.world.layout.PosHash;
import dev.hollowfrost.world.layout.WorldLayout.Lot;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import static dev.hollowfrost.world.gen.Palette.*;
import static dev.hollowfrost.world.gen.IndustrialCity.*;
import static dev.hollowfrost.world.layout.WorldLayout.pick;

/** Each bay, section of pipe and fallen roof depends only on the building address. */
final class Architecture {
    private static final BlockState WINDOW=LiftWorks.state("create:weathered_iron_window");
    private static final BlockState FRAME=LiftWorks.state("framedblocks:framed_slope");
    private static final BlockState BEAM=LiftWorks.state("copycats:copycat_beam");
    private final ChunkWriter w;
    private final Lot lot;
    private final int x,y,z,h,f;
    private final BlockState shell;
    private Architecture(ChunkWriter w,Lot lot){
        this.w=w;this.lot=lot;x=lot.x();y=lot.y();z=lot.z();h=lot.height();f=lot.family();
        shell=lot.layer()==2?CONCRETE_WHITE:lot.layer()==1?CONCRETE_LIGHT:switch(pick(lot.seed()>>>29,4)){case 0->CONCRETE_LIGHT;case 1->STONE_BRICK;case 2->ANDESITE;default->CONCRETE_GRAY;};
    }
    static void build(ChunkWriter w,Lot lot){new Architecture(w,lot).draw();}
    private void box(int a,int b,int c,int d,int e,int g,BlockState mat){w.fill(x+a,y+b,z+c,x+d,y+e,z+g,mat);}
    private void air(int a,int b,int c,int d,int e,int g){w.fillAir(x+a,y+b,z+c,x+d,y+e,z+g);}
    private int roll(int a,int b,int n){return pick(PosHash.hash(lot.seed(),a,b,51),n);}
    private void draw(){
        int top=lot.podium(), cap=lot.floorsTop();
        w.beginBuilding(y,lot.height());
        if(lot.abandoned()){
            Fracture.draw(w,lot);
            w.finishBuilding(lot);
            return;
        }
        if(f>=21){
            wings(top);
            stairs(0,0,top);
            w.finishBuilding(lot);
            return;
        }
        box(-23,0,-21,23,0,21,STONE_BRICK);
        hall(-23,-21,23,21,0,top,10);
        switch(f){
            case 0 -> { // Setback switching tower with a heavy overhanging crown
                hall(-15,-15,15,15,top,cap-10,10);
                hall(-19,-18,19,18,cap-10,cap,10);
                for(int k:new int[]{-15,15})box(k,top,-16,k+1,h-1,-15,RUST);
            }
            case 1 -> { // Canted service ledges under a continuous apartment slab
                for(int b=10;b<=top;b+=10){
                    box(-22,b,22,22,b,25,STONE_BRICK);
                    for(int a=-20;a<=20;a+=5)box(a,b+1,25,a,b+2,25,IRON_BARS);
                }
                for(int a:new int[]{-20,16})box(a,top,-11,a+4,h-2,11,IRON);
            }
            case 2 -> { // Open courtyard tenement
                air(-16,1,-15,-6,top+3,9);
                for(int b=10;b<top;b+=10)box(-16,b,0,-6,b,2,STONE_BRICK);
                for(int a=-23;a<=23;a+=6)box(a,1,22,a+1,top,23,CONCRETE_DARK);
            }
            case 3 -> { // Furnace and twin stacks
                stack(-12,-10,top, h,5);stack(12,-10,top,h-3,4);
                pipeHall(top);
            }
            case 4 -> { // Sawtooth freight sheds
                for(int a=-22;a<=22;a++)box(a,top+Math.floorMod(a+22,6),-21,a,top+Math.floorMod(a+22,6),21,IRON);
                air(-17,1,21,-9,6,21);air(9,1,21,17,6,21);
                for(int a=-15;a<=15;a+=10)box(a,1,-15,a+5,5,-10,SPRUCE_PLANKS);
            }
            case 5 -> { // Rail terminal and gantry crane
                air(-18,1,-22,-10,9,22);
                for(int a:new int[]{-16,-12})box(a,1,-22,a,1,22,RAIL);
                crane(12,top,h-2);
            }
            case 6 -> { // Twin connected archives
                hall(-22,-15,-6,12,top,cap-10,10);hall(6,-15,22,12,top,cap,10);
                for(int b=top+10;b<cap-10;b+=20){box(-6,b,-3,6,b,3,IRON);air(-6,b+1,-2,6,b+4,2);}
                box(-6,top,-4,6,top,4,IRON);
            }
            case 7 -> { // Reservoir drums and inspection collars
                for(int a:new int[]{-11,11})for(int c:new int[]{-10,10})stack(a,c,top,h-3-roll(a,c,14),8);
                pipeHall(top);
            }
            case 8 -> { // Floodworks, three broad circular outfalls
                for(int a:new int[]{-14,0,14}) {
                    for(int dx=-5;dx<=5;dx++)for(int dy=-5;dy<=5;dy++){
                        int r=dx*dx+dy*dy;
                        if(r<=25)box(a+dx,10+dy,19,a+dx,10+dy,27,r>13?RUST:Blocks.AIR.defaultBlockState());
                    }
                    box(a-2,1,27,a+2,7,28,PACKED_ICE);
                }
                crane(-15,top,h-1);pipeHall(top);
            }
            case 10 -> { // Long-distance radio exchange, asymmetric relay blades on a narrow plinth
                hall(-12,-16,12,12,top,cap,10);
                for(int a:new int[]{-15,15}) {
                    box(a,top,-4,a+1,h-1,0,RUST);
                    for(int b=top+8;b<cap;b+=20)box(a-4,b,-5,a+5,b+1,4,IRON);
                }
                for(int b=top+12;b<cap;b+=30)box(-12,b,13,12,b+2,16,COPPER_WEATHERED);
            }
            case 11 -> { // Disused culture basins under a ribbed greenhouse
                for(int a=-22;a<=22;a++){
                    int rise=(int)(5*Math.sqrt(1-a*a/484.0));
                    box(a,top+rise,-20,a,top+rise,20,GLASS);
                    for(int c=-20;c<=20;c+=8) box(a,top+rise,c,a,top+rise,c,IRON);
                }
                for(int a:new int[]{-15,15})for(int b=0;b<top;b+=10){
                    box(a-4,b+1,2,a+4,b+1,16,COPPER_OXIDIZED);
                    box(a-3,b+1,3,a+3,b+1,15,BLUE_ICE);
                    box(a-3,b+2,3,a+3,b+2,15,GLASS);
                    for(int c=4;c<=15;c+=5)box(a,b+6,c,a,b+8,c,CHAIN);
                }
            }
            case 12 -> { // Cascading snow-filled terraces
                for(int b=top;b<cap;b+=10){
                    int r=22-(b-top)*10/(cap-top);
                    hall(-r,-16,r,r-3,b,b+10,10);
                    for(int a=-r;a<r;a+=6)box(a,b,r-2,a+2,b+1,r,COPPER_WEATHERED);
                }
            }
            case 13 -> { // Stacked elevated reading rooms and an overhanging archive
                hall(-10,-16,10,9,top,cap,10);
                for(int b=top;b+10<=cap;b+=20) {
                    hall(-21,-17,21,17,b,b+10,10);
                    box(-21,b+2,17,21,b+5,17,TINTED_GLASS);
                    for(int a=-20;a<21;a+=4)box(a,b+1,18,a,b+8,18,CONCRETE_DARK);
                }
            }
            case 14 -> { // Pipe labyrinth, overhead knock-out drums
                pipeHall(top);
                for(int b=0;b<top;b+=10)for(int a=-18;a<=18;a+=6){
                    box(a,b+1,6,a+1,b+6,7,RUST);
                    box(a,b+6,7,a+1,b+7,21,COPPER_WEATHERED);
                    for(int c=8;c<21;c+=4)box(a-1,b+5,c,a+2,b+8,c,IRON);
                    box(a,b+2,6,a+1,b+2,7,COPPER_OXIDIZED);
                }
                for(int a:new int[]{-14,14})stack(a,8,top,h-2,6);
            }
            case 15 -> { // Processional hall, a high blind nave and two rows of votive stelae.
                air(-12,1,0,12,top,16);
                for(int a=-16;a<=16;a++){
                    int ridge=top+18-Math.abs(a)/2;
                    box(a,ridge-1,-19,a,ridge,19,a%5==0?RUST:CONCRETE_DARK);
                    if(Math.abs(a)==16 || a%4==0)box(a,top,-19,a,ridge,-18,IRON);
                    box(a,top,18,a,ridge,19,STONE_BRICK);
                    if(Math.abs(a)==16)box(a,top,-18,a,ridge,18,shell);
                }
                for(int a:new int[]{-11,11})for(int c=-1;c<=15;c+=5){
                    box(a-1,1,c-1,a+1,11,c+1,CONCRETE_WHITE);
                    box(a-1,11,c-2,a+1,11,c-2,CONCRETE_DARK);
                    box(a,11,c-2,a,11,c-2,LIGHT);
                    box(a,13,c,a,top+10,c,IRON);
                }
                for(int side:new int[]{-1,1}){
                    int a=side*20;
                    box(a-1,top,-20,a+1,h-6,-17,CONCRETE_LIGHT);
                    box(a,h-5,-19,a,h,-19,IRON_BARS);
                    box(a,h-9,-21,a,h-7,-21,LIGHT);
                }
                // A balcony for the top stair landing.
                box(-6,top,-15,6,top,-4,STONE_BRICK);
                box(-7,top+1,-3,7,top+1,-3,IRON_BARS);
            }
            case 16 -> { // Pair of ring tanks on a snowy filtration plant.
                for(int a:new int[]{-12,12}){
                    for(int i=-9;i<=9;i++)for(int j=-9;j<=9;j++){
                        int r=i*i+j*j;
                        if(r>81)continue;
                        int capY=h-(a<0?5:1);
                        if(r>=64){
                            box(a+i,top+1,4+j,a+i,capY,4+j,Math.abs(i)<=2?GLASS:COPPER_OXIDIZED);
                            for(int b=top+2;b<capY;b+=6)box(a+i,b,4+j,a+i,b,4+j,IRON);
                        }else box(a+i,top+1,4+j,a+i,top+2,4+j,BLUE_ICE);
                        box(a+i,capY,4+j,a+i,capY,4+j,r<20?GLASS:CONCRETE_LIGHT);
                    }
                    box(a,top+4,-16,a,top+5,-4,COPPER_WEATHERED);
                    box(a,1,-16,a,top+4,-15,IRON);
                }
            }
            case 17 -> { // Beacon exchange with cantilevered observation drums.
                hall(-8,-14,8,7,top,cap,10);
                for(int b=top+20;b<=cap-10;b+=30){
                    hall(-19,-16,19,16,b,b+10,10);
                    for(int a:new int[]{-20,20})box(a,b+3,-15,a,b+7,15,TINTED_GLASS);
                    box(-20,b+1,-18,20,b+1,-17,IRON);
                }
                for(int a:new int[]{-6,6})box(a,cap,1,a,h,1,IRON_BARS);
                box(-6,h-2,1,6,h-2,1,LIGHT);
            }
            case 18 -> { // Fan hall. The rusted intake wheel is embedded in the south facade.
                air(-16,1,2,16,top-1,19);
                for(int a=-17;a<=17;a++)for(int b=-17;b<=17;b++){
                    int r=a*a+b*b;
                    if(r>289)continue;
                    if(r>225 || r<=12 || Math.floorMod((int)(Math.atan2(b,a)*24/Math.PI)+r/60,6)<2)
                        box(a,21+b,22,a,21+b,24,r>225?IRON:r<=12?LIGHT:RUST);
                }
                for(int side:new int[]{-1,1}){
                    int a=side*19;
                    box(a-2,top,6,a+2,h-9,14,CONCRETE_DARK);
                    for(int b=top+1;b<h-8;b+=4)box(a-3,b,5,a+3,b,15,COPPER_WEATHERED);
                    box(a,h-9,9,a,h,9,IRON_BARS);
                }
            }
            case 19 -> { // Suspended court blocks alternating over the street.
                hall(-9,-14,9,8,top,cap,10);
                for(int b=top;b+10<=cap;b+=10){
                    int sign=b%20==0?1:-1;
                    int lo=sign>0?7:-24,hi=sign>0?24:-7;
                    hall(lo,-13,hi,15,b,b+10,10);
                    air(sign*6,b+1,-3,sign*11,b+4,2);
                    box(lo,b,16,hi,b,18,CONCRETE_LIGHT);
                    box(lo,b+1,18,hi,b+1,18,IRON_BARS);
                }
                for(int a:new int[]{-22,22})box(a,1,12,a+1,cap,13,RUST);
            }
            case 20 -> { // Vaulted snow depot with an overhead trolley beam.
                air(-19,1,0,19,top,18);
                for(int a=-22;a<=22;a++){
                    int e=top+2+(int)Math.sqrt(484-a*a);
                    box(a,e-2,-18,a,e,20,Math.abs(a)<=4?GLASS:CONCRETE_GRAY);
                    for(int c=-18;c<=20;c+=6)box(a,e-3,c,a,e+1,c,IRON);
                    for(int c:new int[]{-18,20})box(a,top,c,a,e,c,a%3==0?RUST:TINTED_GLASS);
                    if(Math.abs(a)>=21)box(a,top,-18,a,e,20,shell);
                }
                box(-22,18,9,22,19,10,RUST);
                for(int a:new int[]{-8,8})box(a,7,9,a,17,9,CHAIN);
                box(-9,6,8,9,7,11,IRON);
                box(-7,top,-15,7,top,-4,CONCRETE_GRAY);
            }
            default -> { // Bombed-out exchange, one standing stair core
                air(5,8,-21,23,h,6);air(-24,top/2,-22,-10,top+3,-1);
                for(int a=-20;a<=20;a+=8)box(a,top+1,20,a,top+1+roll(a,11,5),20,IRON_BARS);
            }
        }
        Skyline.facade(w,lot,top);
        // Localized frost and spalling. Keep the north entrance and service shaft clear.
        for(int i=0;i<7;i++){
            int a=roll(i,34,41)-20,b=top-1-roll(i,56,Math.max(1,top/2)),r=1+roll(i,54,4);
            air(a-r,b,18,a+r,b+r,24);
            if(roll(i,73,2)==0)box(a,1,23,a+1,1,24,STONE_BRICK_CRACKED);
        }
        for(int a=-21;a<=21;a+=6){
            if(roll(a,77,4)>0)box(a,top+1,18,a+3,top+1,21,SNOW_BLOCK);
            box(a,1,-23,a+1,Math.max(3,top-2),-22,CONCRETE_GRAY);
        }
        box(-3,2,-23,-3,3,-23,FRAME);
        box(3,4,-23,3,4,-23,BEAM);

        // Reopen doors and the escape path after all decoration and collapse passes.
        box(-3,0,-27,3,0,27,STONE_BRICK);
        air(-2,1,-28,2,4,28);
        for(int c:new int[]{-22,22}){
            box(-4,5,c-1,4,5,c+1,IRON);
            box(-2,5,c,2,5,c,LIGHT);
            for(int a:new int[]{-4,4})box(a,1,c,a,4,c,RUST);
        }
        stairs(0,0,f==6?top:cap);
        if(f==6){
            box(-18,top,-14,18,top,-11,STONE_BRICK);
            air(-17,top+1,-13,17,top+4,-9);
            stairs(-14,top,cap-10);
            stairs(14,top,cap);
        }
        w.finishBuilding(lot);
    }
    // Rooms are assembled around a common stair core. The facade is evaluated in local
    // coordinates, using the same transform on both sides of every chunk boundary.
    private void wings(int top){
        var pos=w.chunk().getPos();
        double t=(lot.seed()>>>13&1023)*Math.PI/512,cos=Math.cos(t),sin=Math.sin(t);
        int wing=roll(0,30,5);
        for(int px=pos.getMinBlockX();px<=pos.getMaxBlockX();px++)
        for(int pz=pos.getMinBlockZ();pz<=pos.getMaxBlockZ();pz++){
            int dx=px-x,dz=pz-z;
            if(dx*dx+dz*dz>28*28)continue;
            double a=cos*dx+sin*dz,b=cos*dz-sin*dx,u=Math.abs(a),v=Math.abs(b);
            double r=Math.hypot(a,b);
            double footprint=switch(f){
                case 21 -> Math.min(Math.max(u-9,v-24),Math.max(u-24,Math.abs(b+8)-8)); // T substation
                case 22 -> Math.max(Math.max(r-26,12-r),-b-9); // half-ring docks
                case 23 -> Math.min(Math.max(u-24,v-9),Math.max(Math.abs(a-14)-8,v-16));
                case 24 -> Math.min(Math.hypot(a+12,b)-12,Math.hypot(a-12,b)-12);
                case 25 -> Math.max(Math.abs(r-18)-7,Math.min(5-u,5-v)); // annular cooling works
                case 26 -> Math.min(Math.max(Math.abs(u-14)-7,v-17),Math.max(u-20,v-5));
                case 27 -> Math.max(u+v-25,Math.max(u-21,v-19)); // faceted cenotaph
                default -> Math.min(Math.max(Math.abs(u-14)-6,v-15),Math.max(Math.abs(b-10)-7,u-19));
            };
            double core=Math.max(Math.abs(dx)-8,Math.abs(dz+5)-11);
            int levels=top;
            if(core>0 && (f==21||f==24||f==27||f==28) && a>4+wing)levels=Math.max(20,(top/20)*10);
            if(core>0 && f==25)levels=Math.max(20,top-20);
            double edge=Math.min(footprint,core);
            if(edge>0)continue;
            boolean outside=edge> -1.55;
            int bay=(int)Math.floor(a+b+wing);
            var wall=lot.layer()==2?CONCRETE_WHITE:lot.layer()==0?(f%2==1?RUST:CONCRETE_DARK):CONCRETE_LIGHT;
            for(int k=0;k<levels;k+=10){
                w.set(px,y+k,pz,outside?IRON:shell);
                if(outside){
                    boolean rib=Math.floorMod(bay,7)<2;
                    w.fill(px,y+k+1,pz,px,y+k+9,pz,rib?CONCRETE_DARK:wall);
                    if(!rib && f!=27)w.fill(px,y+k+3,pz,px,y+k+5,pz,f==25?IRON_BARS:TINTED_GLASS);
                    if((f==21||f==25)&&rib)w.set(px,y+k+7,pz,COPPER_WEATHERED);
                    if(Math.abs(dx)<3 || Math.abs(dz-2)<3)w.fillAir(px,y+k+1,pz,px,y+k+4,pz);
                }else if(core>0 && Math.abs(dx)>4 && Math.abs(dz-2)>3){
                    if(f==23){
                        if(Math.floorMod(bay,11)==0 && v>4)w.fill(px,y+k+1,pz,px,y+k+9,pz,CONCRETE_LIGHT);
                    }else if(f==27||f==28){
                        if(u>8 && u<10 && v<2)w.fill(px,y+k+1,pz,px,y+k+9,pz,CONCRETE_WHITE);
                    }else if(footprint< -2 && footprint> -4){
                        w.set(px,y+k+7,pz,COPPER_OXIDIZED);
                        if(bay%6==0)w.fill(px,y+k+8,pz,px,y+k+9,pz,CHAIN);
                        if(f==26 || f==22)w.set(px,y+k+1,pz,Math.floorMod(bay,4)==0?RUST:IRON);
                    }
                }
                if(dx==5 && dz==1)w.set(px,y+k+9,pz,LIGHT);
            }
            w.set(px,y+levels,pz,outside?IRON:shell);
            if(outside && f!=22 && Math.floorMod(bay,8)==0)w.fill(px,y+levels+1,pz,px,y+levels+3+wing,pz,IRON_BARS);
            else if(roll(dx,dz,7)>0)w.snowLayer(px,y+levels+1,pz,2+roll(dx,dz,4));
        }
        box(-2,0,-28,2,0,27,CONCRETE_GRAY);
        air(-2,1,-28,2,5,27);
        box(-7,top,-14,7,top,0,shell);
    }
    // Two three-wide, five-step flights per storey, with full-width intermediate landings.
    private void stairs(int mid,int from,int to){
        if(!w.intersects(x+mid-5,z-14,x+mid+5,z))return;
        var south=Blocks.POLISHED_ANDESITE_STAIRS.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.SOUTH);
        var north=south.setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.NORTH);
        air(mid-3,from+1,-13,mid+3,to+4,-3);
        for(int b=from;b<=to;b+=10){
            box(mid-3,b,-13,mid+3,b,-11,CONCRETE_LIGHT);
            // Restore cross corridors through partition walls and the stair lobby.
            int back=-13;
            box(mid-6,b,back,mid+6,b,back+1,STONE_BRICK);
            air(mid-6,b+1,back,mid+6,b+4,back+1);
            if(b==to)break;
            box(mid-3,b+5,-5,mid+3,b+5,-3,CONCRETE_GRAY);
            for(int k=1;k<=5;k++){
                box(mid-3,b+k,k-11,mid-1,b+k,k-11,south);
                box(mid+1,b+5+k,-5-k,mid+3,b+5+k,-5-k,north);
            }
            box(mid,b+1,-9,mid,b+9,-8,IRON);
            box(mid,b+3,-9,mid,b+3,-9,LIGHT);
            box(mid,b+8,-8,mid,b+8,-8,LIGHT);
        }
    }
    private void hall(int left,int back,int right,int front,int base,int roof,int pitch){
        if(!w.intersects(x+left-2,z+back-2,x+right+2,z+front+2))return;
        int mid=(left+right)/2;
        for(int c:new int[]{back,front})box(left,base+1,c,right,roof,c,shell);
        for(int a:new int[]{left,right})box(a,base+1,back,a,roof,front,shell);
        for(int b=base;b<roof;b+=pitch){
            box(left,b,back,right,b,front,b==base?STONE_BRICK:POLISHED_ANDESITE);
            if(b+4>=roof)break;
            for(int a=left+2;a<=right-4;a+=5)for(int c:new int[]{back,front}){
                int mask=roll(a+c,b,10);
                if(mask<2)air(a,b+2,c,a+2,b+3,c);
                else box(a,b+2,c,a+2,b+3,c,mask<8?TINTED_GLASS:WINDOW);
            }
            for(int a:new int[]{left,right})for(int c=back+2;c<front-3;c+=6)box(a,b+2,c,a,b+3,c+3,WINDOW);
            if(f!=1 && b+pitch<=roof && right-left>=28){
                for(int sign:new int[]{-1,1}){
                    int edge=sign<0?left+3:right-3;
                    // Valves, short cable drops and disconnected work benches.
                    if(roll(edge,b,4)!=0){
                        box(edge,b+7,-14,edge,b+7,14,COPPER_WEATHERED);
                        for(int k=-14;k<=14;k+=7){
                            box(edge,b+8,k,edge,b+9,k,CHAIN);
                            box(edge,b+6,k,edge,b+6,k,k==0?LIGHT:IRON);
                        }
                    }
                    if(roll(edge,b,3)!=0){
                        box(edge,b+1,-4,edge+sign,b+1,2,CONCRETE_GRAY);
                        box(edge,b+2,-4,edge+sign,b+2,2,IRON);
                        box(edge,b+3,0,edge,b+3,0,COPPER_OXIDIZED);
                    }
                }
            }
            if(b>base&&b+pitch<=roof) {
                for(int a:new int[]{mid-4,mid+4}){
                    box(a,b+1,back+1,a,b+pitch-1,front-1,CONCRETE_LIGHT);
                    for(int c=back+4;c<front-2;c+=9)air(a,b+1,c,a,b+3,c+1);
                }
                if(roll(b,65,3)==1)air(left+2,b,back+3,left+5,b,back+6);
                if(roll(b,61,2)==0)box(mid+1,b+pitch-1,1,mid+1,b+pitch-1,1,LIGHT);
            }
        }
        box(left,roof,back,right,roof,front,STONE_BRICK);
        if(w.intersects(x+left,z+back,x+right,z+front)){
            // Broad wind shadows and snow banks around rooftop machinery.
            for(int xx=Math.max(left,w.chunk().getPos().getMinBlockX()-x);xx<=Math.min(right,w.chunk().getPos().getMaxBlockX()-x);xx++)
            for(int zz=Math.max(back,w.chunk().getPos().getMinBlockZ()-z);zz<=Math.min(front,w.chunk().getPos().getMaxBlockZ()-z);zz++){
                double d=Math.sin((xx+(lot.seed()&15))*.26+zz*.1)+Math.cos(zz*.38+roof);
                if(d>-.94)w.snowLayer(x+xx,y+roof+1,z+zz,Math.clamp(3+(int)(d*1.95),1,7));
            }
        }
        for(int a=left;a<right-4;a+=6)if(roll(a,roof,3)!=0)box(a,roof+1,back,a+4,roof+1,back+2,SNOW_BLOCK);
        for(int i=0;i<4;i++){
            int a=left+2+roll(i,roof,right-left-6);
            int c=back+2+roll(i+9,roof,front-back-6);
            air(a,roof,c,a+3,roof+1,c+3);
        }
    }
    private void pipeHall(int top){
        for(int a:new int[]{-18,-12,12,18}){
            box(a,1,-18,a,top-2,-18,COPPER_WEATHERED);
            for(int c=-18;c<=18;c++){
                BlockState mat=c%5==0?IRON:COPPER_OXIDIZED;
                box(a-1,top-4,c,a+1,top-3,c,mat);
                if(c%5==0)box(a,top-2,c,a,top-1,c,CHAIN);
            }
        }
    }
    private void stack(int a,int c,int floor,int top,int r){
        for(int dx=-r;dx<=r;dx++)for(int dz=-r;dz<=r;dz++){
            int rr=dx*dx+dz*dz;
            if(rr>r*r||rr<(r-1)*(r-1))continue;
            box(a+dx,floor+1,c+dz,a+dx,top,c+dz,shell);
            for(int b=floor+5;b<=top;b+=10)box(a+dx,b,c+dz,a+dx,b,c+dz,RUST);
            if(roll(dx,dz,6)>0)box(a+dx,top,c+dz,a+dx,top,c+dz,SNOW_BLOCK);
        }
        // Open inspection hatches on both sides of every drum and flue.
        box(a-1,floor,c-r-1,a+1,floor,c+r+1,IRON);
        air(a-1,floor+1,c-r-1,a+1,floor+4,c+r+1);
    }
    private void crane(int a,int base,int top){
        for(int i=0;i<3;i++){
            box(a+i,base,-3,a+i,top-1,-3,IRON);
            box(a+i,top-2,-11,a+i,top-2,22,RUST);
        }
        for(int k=0;k<21;k++)box(a+1,top-1-k/3,k,a+1,top-1-k/3,k,IRON_BARS);
        box(a+1,base+1,21,a+1,top-2,21,CHAIN);
    }
}
