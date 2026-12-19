package dev.hollowfrost.world.gen;

import net.minecraft.world.level.block.Blocks;
import static dev.hollowfrost.world.gen.Palette.*;
import static dev.hollowfrost.world.gen.IndustrialCity.*;

/** Free-standing stacks flank the two central aisles. All decks and the main
 * stairwell are carved before furnishing; the hall has no ticking lecterns. */
final class GrandLibrary {
    private GrandLibrary(){}
    static void floor(ChunkWriter w,int x,int y,int z,int a,int b,int floor,
                      boolean face,int module,boolean lobby,boolean access){
        int u=Math.abs(a);
        if(face){
            if(lobby || floor==0&&access)return;
            boolean pier=module<=1;
            w.fill(x,y+1,z,x,y+9,z,pier?CONCRETE_WHITE:CONCRETE_LIGHT);
            if(!pier){
                w.fill(x,y+2,z,x,y+7,z,module==4?COPPER_WEATHERED:GLASS);
                w.set(x,y+8,z,SPRUCE_PLANKS);
                if(module==3&&floor%30==0)w.set(x,y+8,z,LIGHT);
            }
            return;
        }
        if(lobby||u<=5||Math.abs(b-8)<=2){
            if(b==3&&u<=4){
                w.set(x,y,z,SPRUCE_PLANKS);
                w.set(x,y+9,z,u==0?LIGHT:COPPER_WEATHERED);
            }
            return;
        }
        // A wood and brass reading desk between each pair of stacks.
        int aisle=(u-6)%10,run=Math.floorMod(b+10,15);
        if((aisle==2||aisle==7)&&run<=10){
            w.fill(x,y+1,z,x,y+6,z,SPRUCE_PLANKS);
            if(run%5!=0){
                w.fill(x,y+2,z,x,y+5,z,Blocks.BOOKSHELF.defaultBlockState());
                w.set(x,y+4,z,SPRUCE_PLANKS);
            }else w.fill(x,y+1,z,x,y+6,z,IRON);
            w.set(x,y+7,z,SMOOTH_STONE_SLAB);
        }else if(aisle==4&&run>=2&&run<=8){
            w.set(x,y+1,z,SPRUCE_PLANKS);
            if(run==5){w.set(x,y+2,z,COPPER_WEATHERED);w.set(x,y+3,z,LIGHT);}
        }else if(aisle==5&&(run==3||run==7))w.set(x,y+1,z,SMOOTH_STONE_SLAB);
        if(aisle==0&&run==12){
            w.fill(x,y+7,z,x,y+9,z,CHAIN);w.set(x,y+6,z,LIGHT);
        }
    }
    static void lantern(ChunkWriter w,int x,int y,int z,int dx,int dz){
        int a=Math.abs(dx),b=Math.abs(dz);
        boolean rib=b%5==0||a==10;
        if(a>10||b>10)return;
        int rise=2+(10-a)/2;
        if(a==10||b==10)w.fill(x,y+1,z,x,y+rise,z,CONCRETE_WHITE);
        else w.set(x,y,z,GLASS);
        w.set(x,y+rise,z,rib?COPPER_WEATHERED:GLASS);
        if(a==0&&rib)w.set(x,y+rise-1,z,LIGHT);
    }
}
