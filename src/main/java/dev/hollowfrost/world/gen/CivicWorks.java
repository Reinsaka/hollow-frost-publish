package dev.hollowfrost.world.gen;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import static dev.hollowfrost.world.gen.Palette.*;
import static dev.hollowfrost.world.gen.IndustrialCity.*;

/** Envelope details are confined to one wall column and the guaranteed stair-core roof.
 * The shared floor painter keeps all public routes and collapsed bays authoritative. */
final class CivicWorks {
    private static final BlockState SMOKE=Blocks.GRAY_STAINED_GLASS.defaultBlockState();
    private static final BlockState LENS=Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState();
    private CivicWorks(){}
    static void facade(ChunkWriter w,int x,int y,int z,int t,int phase,int kind,int floor,BlockState stone){
        int slot=Math.floorMod(t+phase,12);
        switch(kind){
            case 29 -> { // continuous horizontal windows and alternating spandrels
                w.fill(x,y+1,z,x,y+2,z,CONCRETE_LIGHT);
                w.fill(x,y+3,z,x,y+6,z,slot%6==0?IRON:SMOKE);
                w.fill(x,y+7,z,x,y+8,z,CONCRETE_LIGHT);
                w.set(x,y+9,z,floor%30==20?RUST:CONCRETE_DARK);
            }
            case 30 -> { // fluted white sanctuary with full-height slit lights
                w.fill(x,y+1,z,x,y+9,z,slot<2?CONCRETE_LIGHT:slot==2?LENS:CONCRETE_WHITE);
                if(slot==2&&floor%30==0)w.set(x,y+2,z,LIGHT);
                if(floor%40==30)w.set(x,y+9,z,COPPER_WEATHERED);
            }
            case 31 -> { // filtrate sight glass, copper riser and paired tank bands
                w.fill(x,y+1,z,x,y+9,z,slot<2?COPPER_WEATHERED:slot==5?LENS:stone);
                w.set(x,y+2,z,IRON);
                w.set(x,y+8,z,RUST);
            }
            case 32 -> { // slatted intake bays
                w.fill(x,y+1,z,x,y+9,z,slot<2?IRON:CONCRETE_GRAY);
                if(slot>=2){
                    w.fill(x,y+3,z,x,y+7,z,TINTED_GLASS);
                    for(int i=3;i<=7;i+=2)w.set(x,y+i,z,RUST);
                }
            }
        }
    }
    static void crown(ChunkWriter w,int x,int y,int z,int a,int b,int kind){
        int u=Math.abs(a),v=Math.abs(b),r=a*a+b*b;
        switch(kind){
            case 29 -> { // pairs of clerestories
                if(u<=10 && v>=5 && v<=8){
                    w.fill(x,y+1,z,x,y+2,z,u%5==0||v==5?IRON:SMOKE);
                    w.set(x,y+3,z,CONCRETE_LIGHT);
                }
            }
            case 30 -> { // stepped cornice and oculus
                int h=1+(11-Math.max(u,v))/2;
                w.fill(x,y+1,z,x,y+h,z,r<16?LENS:CONCRETE_WHITE);
                if(r>=16&&r<=25)w.set(x,y+h+1,z,COPPER_WEATHERED);
            }
            case 31 -> {
                if(r<=110){
                    w.fill(x,y+1,z,x,y+4,z,r>80?CONCRETE_LIGHT:SMOKE);
                    w.set(x,y+5,z,r>80?IRON:LENS);
                }
                if(u>=5&&u<=7&&v<=1)w.fill(x,y+6,z,x,y+9,z,COPPER_WEATHERED);
            }
            case 32 -> { // enclosed fan with six swept blades
                if(r<=121){
                    w.fill(x,y+1,z,x,y+3,z,r>=92?RUST:CONCRETE_DARK);
                    if(r<92 && (r<=9 || Math.cos(6*Math.atan2(b,a)-r*.018)>.12))
                        w.set(x,y+4,z,r<=9?IRON:CONCRETE_LIGHT);
                }
            }
        }
    }
}
