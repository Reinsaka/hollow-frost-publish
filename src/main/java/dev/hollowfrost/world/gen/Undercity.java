package dev.hollowfrost.world.gen;

import dev.hollowfrost.ModLootTables;
import dev.hollowfrost.world.layout.*;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import static dev.hollowfrost.world.gen.Palette.*;
import static dev.hollowfrost.world.gen.IndustrialCity.*;

public final class Undercity {
    public static void paint(ChunkContext c){
        var m=c.layout();var w=c.writer();
        var d=m.local(c.minX(),c.minZ());
        for(int l=0;l<3;l++){
            int h=d.half(l),top=m.settings().y(l),y=top-25;
            if(h==0||!w.intersects(d.x()-h,d.z()-h,d.x()+h,d.z()+h))continue;
            var p=m.plan(d,l);
            var routes=p.tunnels.bin(c.minX(),c.minZ());
            if(routes!=null)for(int x=c.minX();x<=c.maxX();x++)for(int z=c.minZ();z<=c.maxZ();z++){
                double road=CityPlan.Network.distance(routes,x,z);
                if(road>2||!d.contains(x,z,l))continue;

                boolean shaft=false;
                for(var t:d.lifts())if(t.layer()+1==l && t.touches(x,z,42))shaft=true;
                if(shaft)continue;
                double rim=p.pitDistance(x,z);
                if(rim<0){
                    // Snapped floor joists, dangling exposed pipes, no intact route across the void.
                    int torn=9+(int)Math.round(8*m.noise().value(x/9.,z/9.,442));
                    if(rim> -torn && road<=0)w.set(x,y,z,road> -2?RUST:CONCRETE_DARK);
                    if(rim> -torn-4 && road>=-2 && road<=0)w.set(x,y-1,z,IRON);
                    if(rim> -4 && road< -2)w.set(x,y+8,z,IRON);
                    if(rim> -2 && road> -1.5 && road<=0)w.set(x,y+4,z,LIGHT);
                    if(rim> -14 && road>0 && road<1.7)w.set(x,y+5,z,COPPER_WEATHERED);
                    if(rim> -6 && road>0 && (m.noise().hash(x,z,962)&15)==0)
                        w.fill(x,y-8,z,x,y+4,z,CHAIN);
                    continue;
                }
                int roof=y+(road< -2?10:8);
                if(road>0){
                    w.fill(x,y-1,z,x,roof,z,road>1?CONCRETE_DARK:CONCRETE_GRAY);
                    w.set(x,y+5,z,COPPER_OXIDIZED);
                    continue;
                }
                w.fill(x,y-1,z,x,y,z,road> -1.4?IRON:CONCRETE_LIGHT);
                w.fillAir(x,y+1,z,x,roof-1,z);
                w.set(x,roof,z,CONCRETE_DARK);
                if(road> -1.5){
                    boolean bracket=(m.noise().hash(x,z,194)&31)==0;
                    w.set(x,y+5,z,bracket?LIGHT:COPPER_WEATHERED);
                    if(bracket)w.fill(x,y+6,z,x,roof-1,z,IRON_BARS);
                }
            }
            for(var r:p.rooms)if(w.intersects(r.x()-r.size(),r.z()-r.size(),r.x()+r.size(),r.z()+r.size()))hall(c,p,r,y,false);
            for(var r:p.sheared)if(w.intersects(r.x()-20,r.z()-20,r.x()+20,r.z()+20))hall(c,p,r,y,true);
            for(var entry:p.stairs)steps(c,entry.x(),entry.z(),top);
        }
    }
    private static void hall(ChunkContext c,CityPlan p,CityPlan.Room r,int y,boolean torn){
        int size=r.size(),kind=r.kind(),cx=r.x(),cz=r.z();
        var w=c.writer();
        for(int x=c.minX();x<=c.maxX();x++)for(int z=c.minZ();z<=c.maxZ();z++){
            int a=x-cx,b=z-cz,u=Math.abs(a),v=Math.abs(b);
            double radius=switch(kind){
                case 0,4->Math.hypot(u,v);
                case 2,6->Math.max(u,v*1.23);
                case 5->Math.max(Math.max(u,v),(u+v)*.69);
                default->Math.max(u,v);
            };
            if(radius>size)continue;
            int roof=y+13-(int)(radius*3/size);
            if(torn){
                double lip=p.pitDistance(x,z);
                long h=PosHash.hash(r.key(),x,z,704);
                if(lip<0){
                    if(lip> -9 && (v==2 || u==7) && (h&7)!=0)w.set(x,y+6,z,RUST);
                    if(lip> -6 && (v==3||u==5))w.set(x,roof-1,z,COPPER_WEATHERED);
                    if(lip> -4 && (h&15)==0)w.fill(x,y-6,z,x,y,z,CHAIN);
                    continue;
                }
                if(lip<3){
                    w.fillAir(x,y+1,z,x,roof,z);
                    w.set(x,y,z,(h&3)==0?STONE_BRICK_CRACKED:RUST);
                    if(lip<1.2 && (h&3)!=0)w.set(x,y+1,z,IRON_BARS);
                    if(v==2||u==7)w.set(x,y+6,z,IRON);
                    if(u==5||v==3)w.set(x,roof,z,COPPER_WEATHERED);
                    if(lip<1.4 && (h&15)==0)w.set(x,y+2,z,LIGHT);
                    continue;
                }
            }
            boolean door=p.tunnels.distance(x,z)<=0 || Math.min(u,v)<4;
            if(radius>size-1.5 && !door){
                w.fill(x,y,z,x,roof,z,kind==6?CONCRETE_WHITE:CONCRETE_GRAY);
                if((u+v)%6<3)w.set(x,y+4,z,TINTED_GLASS);
                continue;
            }
            w.fillAir(x,y+1,z,x,roof-1,z);
            w.set(x,roof,z,(a+b)%7==0?IRON:CONCRETE_DARK);
            w.set(x,y,z,u==3||v==3?COPPER_WEATHERED:CONCRETE_LIGHT);
            if(u==3 && v==3){
                w.fill(x,y+8,z,x,roof-1,z,CHAIN);
                w.set(x,y+7,z,LIGHT);
            }
            if((u==3&&v==size-5)||(v==3&&u==size-5)){
                w.set(x,y,z,LIGHT);
                w.set(x,y+6,z,LIGHT);
                w.fill(x,y+7,z,x,roof-1,z,IRON_BARS);
            }
            if(u>3&&v>3 && Math.min(u,v)==5 && Math.max(u,v)%7==0)w.fill(x,y+1,z,x,roof,z,IRON);
            if(u>3 && v>3 && radius<size-2){
                switch(kind){
                    case 0 -> w.fill(x,y-2,z,x,y,z,Math.min(u,v)==4?COPPER_OXIDIZED:WATER);
                    case 1 -> {if(v%6<3)for(int i=2;i<=8;i+=3)w.set(x,y+i,z,u%4==0?RUST:SPRUCE_PLANKS);}
                    case 2 -> {if(u>6)w.fill(x,y+1,z,x,y+1+v%3,z,u%6==0?IRON:CONCRETE_DARK);}
                    case 3 -> {if((u==7 && v%9>2)||(v==8 && u%8>2))w.fill(x,y+1,z,x,y+6,z,CONCRETE_LIGHT);}
                    case 4 -> {if(u+v>11)w.fill(x,y+1,z,x,y+7,z,(u+v)%4==1?IRON:COPPER_OXIDIZED);}
                    case 5 -> {if(u==6||u==8)w.fill(x,y+1,z,x,y+2,z,v%3==0?RUST:IRON);}
                    case 6 -> {if(v==6 && u%4==0)w.fill(x,y+1,z,x,y+8,z,CONCRETE_WHITE);}
                    default -> {if(v==8)w.fill(x,y+2,z,x,y+3,z,u%4==0?IRON:COPPER_WEATHERED);}
                }
            }
            if(kind==1||kind==3||kind==7){
                if(v<=2 || (u>=size-5 && v<size-4))w.set(x,y+6,z,IRON);
                if(v==2 && u<size-6)w.set(x,y+7,z,IRON_BARS);
                if(a>=-8&&a< -2&&b>=-1&&b<=1){
                    w.fillAir(x,y+1,z,x,y+9,z);
                    w.set(x,y+9+a,z,Blocks.STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING,Direction.EAST));
                }
            }
            if(kind==6 && u<=3 && v<=3){
                w.fill(x,y-2,z,x,y-1,z,CONCRETE_WHITE);
                w.setAir(x,y,z);
                if(u==3||v==3)w.set(x,y,z,Blocks.QUARTZ_STAIRS.defaultBlockState()
                    .setValue(StairBlock.FACING,u==3?(a>0?Direction.EAST:Direction.WEST):(b>0?Direction.SOUTH:Direction.NORTH)));
            }
            if(kind==5 && u==7 && v<size-3){
                w.set(x,y+6,z,IRON);
                if(v%5==0)w.fill(x,y+7,z,x,roof,z,CHAIN);
                if(v==0)w.set(x,y+5,z,LIGHT);
            }
        }
        if(!torn && Math.floorMod(r.key(),10)<6){
            int bx=cx+((r.key()&1)==0?-3:3),bz=cz+4;
            w.fillAir(bx,y+1,bz,bx,y+3,bz);
            w.chest(bx,y+1,bz,Direction.NORTH,kind==3?ModLootTables.CITY_SUPPLY:ModLootTables.INDUSTRIAL_SUPPLY,r.key());
        }
    }
    private static void steps(ChunkContext c,int end,int z,int top){
        var w=c.writer();
        if(!w.intersects(end-30,z-4,end+5,z+4))return;
        var state=Blocks.DEEPSLATE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING,Direction.WEST);
        long seed=PosHash.hash(c.layout().seed(),end,z,top,817);
        var wear=new StairWear(seed,25,5,3,22,4,false);
        for(int i=-4;i<=25;i++){
            int x=end-25+i,y=top-Math.max(0,i);
            w.fillAir(x,y+1,z-2,x,top+7,z+2);
            for(int k=-2;k<=2;k++){
                int loss=i<1||k==0?0:wear.at(i,k+2);
                if(loss==2){
                    w.fillAir(x,y-2,z+k,x,y,z+k);
                    w.set(x,y-3,z+k,RUST);
                }else{
                    w.set(x,y-1,z+k,loss==1?RUST:IRON);
                    w.set(x,y,z+k,i<=0?CONCRETE_LIGHT:loss==1?
                        Blocks.COBBLESTONE_STAIRS.defaultBlockState().setValue(StairBlock.FACING,Direction.WEST):state);
                }
            }
            for(int edge:new int[]{z-3,z+3}){
                w.fill(x,y,edge,x,top,edge,CONCRETE_GRAY);
                if(i<1 || wear.at(i,edge<z?0:4)!=2)w.set(x,top+1,edge,i%6==0?LIGHT:IRON_BARS);
                if(i%6==0)w.set(x,y+2,edge,LIGHT);
            }
        }
    }
}
