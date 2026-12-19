package dev.hollowfrost.world.layout;

import static dev.hollowfrost.world.layout.WorldLayout.pick;

/** Seeded fracture patches in stair coordinates. No divisions into recurring repair bays. */
public final class StairWear {
    private final int width;
    private final byte[] mask;
    public StairWear(long seed,int length,int width,int start,int stop,int count,boolean caveIn){
        this.width=width;
        mask=new byte[(length+1)*width];
        var rng=new WorldLayout.Rng(seed);
        for(int n=0;n<count;n++){
            int center=start+rng.nextInt(stop-start+1);
            int type=caveIn && n==0?4:rng.nextInt(4);
            double radius=switch(type){
                case 0->.65+rng.nextDouble();
                case 1->1.1+width*rng.nextDouble()*.47;
                case 2->width*.78;
                case 3->width*(.15+.33*rng.nextDouble());
                default->width*(.93+.36*rng.nextDouble());
            };
            double run=switch(type){
                case 0->1.15;
                case 1->1.5+rng.nextDouble()*4;
                case 2->.72+rng.nextDouble()*.85;
                case 3->2+rng.nextDouble()*2.5;
                default->6+rng.nextDouble()*8;
            };
            double slope=(rng.nextDouble()-.5)*(type==2?2.4:.83);
            int edge=type==1?(rng.nextBoolean()?0:width-1):type>=2&&type!=3?width/2:rng.nextInt(width);
            for(int h=Math.max(start,center-24);h<=Math.min(stop,center+24);h++)for(int j=0;j<width;j++){
                double u=(h-center-(j-edge)*slope)/run,v=(j-edge)/radius;
                long k=PosHash.hash(seed,h,j,422+n);
                double r=u*u+v*v+pick(k,101)*.006;
                int a=h*width+j;
                if(r<1.28)mask[a]=2;
                else if(r<1.83 && mask[a]==0 && (k&2)==0)mask[a]=1;
            }
        }
    }
    public int at(int h,int j){return mask[h*width+Math.clamp(j,0,width-1)];}
    public static StairWear tower(WorldLayout.Lift lift,long seed,int height){
        long s=lift.flightWear(seed,581);
        return new StairWear(s,height,10,7,height-17,9+pick(s>>>11,9),pick(s,100)<65);
    }
}
