package dev.hollowfrost.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.hollowfrost.vehicle.HalfTrack;
import dev.hollowfrost.vehicle.HalfTrackBounds;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import java.util.EnumSet;

/** Model coordinates are sixteenths of a block, with the fork at +Z. */
@EventBusSubscriber(modid="hollowfrost", value=Dist.CLIENT)
public final class HalfTrackRenderer extends EntityRenderer<HalfTrack> {
    private static final ResourceLocation PAINT = ResourceLocation.withDefaultNamespace("textures/block/white_concrete.png");
    private static final ModelPart.Cube UNIT = new ModelPart.Cube(0,0,-.5f,-.5f,-.5f,1,1,1,
        0,0,0,false,4,2,EnumSet.allOf(Direction.class));
    private static final int PALE=0xf1d39a, SAND=0xdcb774, EDGE=0x99764a, UNDER=0x534837;
    private static final int IRON=0x554f45, STEEL=0x968a72, RUBBER=0x292829, BLACK=0x181a1c;
    private static final int LEATHER=0x673c28, CANVAS=0x848056, WOOD=0x9e5930, BRASS=0xe4ae54;

    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(HalfTrack.TYPE.get(), HalfTrackRenderer::new);
    }

    public HalfTrackRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 1.18f;
    }

    @Override public ResourceLocation getTextureLocation(HalfTrack entity) { return PAINT; }

    @Override public void render(HalfTrack car, float yaw, float partial, PoseStack pose,
                                 MultiBufferSource buffer, int light) {
        pose.pushPose();
        pose.translate(0, Mth.lerp(partial, car.previousSuspension, car.suspension), 0);
        pose.mulPose(Axis.YP.rotationDegrees(-yaw));
        pose.mulPose(Axis.XP.rotationDegrees(car.getViewXRot(partial)));
        pose.mulPose(Axis.ZP.rotationDegrees(Mth.lerp(partial, car.previousBank, car.bank)));
        pose.scale(HalfTrack.WIDTH_SCALE, HalfTrack.HEIGHT_SCALE, 1);
        var mesh = new Mesh(pose, buffer.getBuffer(RenderType.entityCutout(PAINT)), light);
        float travel = 16*Mth.lerp(partial,car.previousDistance,car.distance);
        float steering = Mth.lerp(partial,car.previousTurn,car.turn);
        mesh.chassis();
        float differential = Mth.lerp(partial,car.previousDifferential,car.differential);
        mesh.belt(-1,travel-differential);
        mesh.belt(1,travel+differential);
        mesh.fork(travel,steering,car.lit());
        pose.popPose();
        super.render(car,yaw,partial,pose,buffer,light);
    }

    private record Mesh(PoseStack pose, VertexConsumer vertices, int light) {
        void pivot(double x, double y, double z) {
            pose.pushPose();
            pose.translate(x/16,y/16,z/16);
        }
        void box(int color,double x,double y,double z,double width,double height,double depth) {
            pivot(x,y,z);
            pose.scale((float)width,(float)height,(float)depth);
            UNIT.compile(pose.last(),vertices,color==0xfff5cc ? LightTexture.FULL_BRIGHT : light,
                OverlayTexture.NO_OVERLAY,0xff000000 | color);
            pose.popPose();
        }
        void chassis() {
            box(UNDER,0,7,-4,17,6,36);
            box(IRON,0,5,-6,14,2,33);
            box(SAND,0,11,-5,21,3,37);
            for(int side : new int[]{-1,1}) {
                // Long fenders, rounded shoulders and external panniers.
                box(EDGE,side*10,11.6,-4,7,1,38);
                box(PALE,side*10,12.5,-4,7,1.2,38);
                box(SAND,side*9.4,14,6,4,3,16);
                box(PALE,side*9.4,15.6,6,4.2,.5,16);
                box(IRON,side*9.4,16,5,2.1,.45,2.1);
                pivot(side*10,11.1,16);
                pose.mulPose(Axis.XP.rotationDegrees(38));
                box(SAND,0,0,0,6.8,1.2,4.9);
                pose.popPose();
                box(EDGE,side*11,15.1,-11,5,5,21);
                box(SAND,side*11,15.3,-11,5.2,4.6,20.5);
                box(PALE,side*11,17.7,-11,5.3,.65,21.1);
                for(int z : new int[]{-19,-12,-4}) {
                    box(UNDER,side*13.7,15.4,z,.3,4.9,.55);
                    box(STEEL,side*13.9,16.3,z,.3,1.3,.9);
                }
                for(int z=0;z<5;z++) box(UNDER,side*11.46,14.1,1+z*1.35,.2,1.7,.57);
                box(IRON,side*10,14,-22,2,2,1);
                box(0xab3620,side*10,14,-22.65,1.5,1.4,.45);
                // Folded canvas and two leather tie-downs.
                box(CANVAS,side*11,19.25,-9,4.1,2.6,13.5);
                box(0xa69d6e,side*11,20.6,-9,3.3,.55,13);
                for(int z : new int[]{-13,-5}) box(LEATHER,side*11,19.4,z,4.23,3.15,.78);
            }
            // Tandem saddles, central louvred engine hump and rear cargo chest.
            box(UNDER,0,13.5,8,9,2,8);
            box(LEATHER,0,15,8,10,1.6,8.5);
            box(SAND,0,15,-1,15,6,6);
            box(PALE,0,18.1,-1,14,.8,6);
            for(int z=-3;z<=1;z++) box(IRON,0,18.6,z,10,.35,.45);
            box(UNDER,0,14.4,-10,14,3,11);
            box(LEATHER,0,16.5,-10,13,1.7,10);
            box(IRON,0,13,-21,16,1,10);
            box(WOOD,0,17,-21,15,7,9);
            for(int i=0;i<3;i++) box(0xc78342,0,14.7+i*1.9,-25.6,14,1.64,.25);
            box(UNDER,0,20.35,-21,15.4,.6,9.5);
            box(0xd59954,0,21.3,-21,15.3,1.45,9.3);
            for(int side : new int[]{-1,1}) box(IRON,side*5.2,17.9,-21,.85,8.7,9.8);
            box(IRON,0,19.6,-26.1,2.5,3.4,.55);
            box(BRASS,0,19.8,-26.46,1.5,2.4,.35);
            // Match the walkable top of each rib, including the vertical model scale.
            double depth = HalfTrackBounds.STEP_DEPTH * 16;
            for(int i=0;i<HalfTrackBounds.STEP_COUNT;i++) {
                double y=HalfTrackBounds.stepTop(i)*16/HalfTrack.HEIGHT_SCALE-.78;
                double z=HalfTrackBounds.TAIL*16+(i+.5)*depth;
                box(IRON,0,y,z,20,1.2,depth);
                box(EDGE,0,y+.1,z-depth/2,20,.9,.35);
                for(int j=-4;j<=4;j++) box(STEEL,2*j,y+.68,z,1,.2,depth-.4);
                for(int side : new int[]{-1,1}) {
                    box(UNDER,side*9,y-1,z+2,1.3,1.6,8);
                    if(i+1<HalfTrackBounds.STEP_COUNT) box(IRON,side*9,y+2,z+2.5,1.25,5.5,1.25);
                    box(BRASS,side*9,y+.05,z-depth/2-.2,1.6,.7,.2);
                }
            }
        }
        // An articulated belt along two straight runs and two half circles.
        void belt(int side, float travel) {
            double radius=4.55, arc=Math.PI*radius, length=2*(30+arc);
            pivot(side*10,5.1,-4);
            box(IRON,0,0,0,4.1,5,30);
            for(int i=0;i<6;i++) {
                pivot(0,0,-15+i*6);
                float r=(i==0||i==5)?3.93f:3.3f;
                pose.mulPose(Axis.XP.rotation(travel/r));
                wheel(r,4.25,side,false);
                pose.popPose();
            }
            for(int i=0;i<46;i++) {
                double t=(i*length/46+travel)%length;
                if(t<0)t+=length;
                double angle, z;
                if(t<30){angle=0;z=t-15;}
                else if(t<30+arc){angle=(t-30)/radius;z=15;}
                else if(t<60+arc){angle=Math.PI;z=45+arc-t;}
                else {angle=Math.PI+(t-60-arc)/radius;z=-15;}
                pivot(0,radius*Math.cos(angle),z+radius*Math.sin(angle));
                pose.mulPose(Axis.XP.rotation((float)angle));
                box(RUBBER,0,0,0,5.1,.93,2.02);
                box(i%3==0?STEEL:IRON,0,.51,0,5.45,.38,.76);
                pose.popPose();
            }
            pose.popPose();
        }
        void wheel(double radius, double width, int side, boolean front) {
            int count=front?20:12;
            for(int i=0;i<count;i++){
                pose.pushPose();
                pose.mulPose(Axis.XP.rotationDegrees(i*360f/count));
                double rim=front?1.27:.78;
                box(front?RUBBER:UNDER,0,radius-rim/2,0,width,rim,2*radius*Math.tan(Math.PI/count)+.12);
                box(front?STEEL:SAND,0,radius-rim,0,width+.15,.5,2*radius*Math.PI/count);
                if(i%2==0)box(front?STEEL:EDGE,0,(radius-rim)*.5,0,width*.78,radius-rim,front?.34:1.06);
                pose.popPose();
            }
            box(IRON,0,0,0,width+.32,2.5,2.5);
            box(PALE,side*(width/2+.31),0,0,.6,1.45,1.45);
        }
        void fork(float travel, float steering, boolean lit) {
            pivot(0,0,18);
            pose.mulPose(Axis.YP.rotationDegrees(-steering));
            pivot(0,6.35,6);
            pose.mulPose(Axis.XP.rotation(travel/6.35f));
            wheel(6.35,2.9,1,true);
            pose.popPose();
            for(int side : new int[]{-1,1}) {
                pivot(side*2.12,13,3.6);
                pose.mulPose(Axis.XP.rotationDegrees(-21));
                box(STEEL,0,0,0,1,15,1);
                box(EDGE,0,3,0,1.45,7.5,1.45);
                pose.popPose();
                box(RUBBER,side*5.3,21,-1,3.8,1.1,1.2);
                box(IRON,side*2.8,6.35,6,.65,1.4,1.4);
            }
            for(int i=-4;i<=3;i++) {
                pivot(0,6.35,6);
                pose.mulPose(Axis.XP.rotationDegrees(15*i));
                box(SAND,0,7.18,0,3.9,.75,2.05);
                pose.popPose();
            }
            box(EDGE,0,16.25,-2,3.5,4,7);
            box(STEEL,0,21,-1,10,1,1);
            box(IRON,0,19.8,.6,5.5,2,2);
            pivot(0,20.3,3.6);
            pose.mulPose(Axis.XP.rotationDegrees(10));
            for(int i=0;i<8;i++) {
                pose.pushPose();
                pose.mulPose(Axis.ZP.rotationDegrees(45*i));
                box(SAND,0,2.54,0,2.2,.94,4.6);
                box(IRON,0,2.56,2.3,2.26,.65,.6);
                pose.popPose();
            }
            int lens=lit?0xfff5cc:STEEL;
            box(lens,0,0,2.3,4.45,3.1,.52);
            box(lens,0,0,2.3,3.1,4.45,.54);
            pose.popPose();
            pose.popPose();
        }
    }
}
