package dev.hollowfrost;

/** Serialized with the generator so a data pack change cannot move an existing city's streets. */
public record HollowConfig(int base, int gap, double first, double second, double third,
        double barren, double rock, double abandonedChance, double wildChestChance,
        int snowTicks, int clearTicks) {
    public static final HollowConfig DEFAULT = new HollowConfig(64,240,.30,.40,.50,.10,.05,.40,.03,7200,2400);
    public HollowConfig {
        if (base < 32 || base > 256 || gap < 240 || gap > 316 || barren < 0 || rock < 0 ||
            barren+rock > .5 || snowTicks<20 || clearTicks<20) throw new IllegalArgumentException("Unsafe layer, climate or cycle settings");
        for(double p:new double[]{first,second,third}) if (!(p>=.22 && p<=.50)) throw new IllegalArgumentException("City projection must be 0.22 .. 0.50");
        for(double p:new double[]{abandonedChance,wildChestChance}) if (!(p>=0 && p<=1)) throw new IllegalArgumentException("Invalid probability");
    }
    public int y(int layer){ return base+layer*gap; }
    public double coverage(int layer) { return layer==0?first:layer==1?second:third; }
}
