package dev.hollowfrost.world;

import com.mojang.serialization.*;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.hollowfrost.HollowConfig;
import dev.hollowfrost.world.gen.*;
import dev.hollowfrost.world.gen.Palette;
import dev.hollowfrost.world.layout.WorldLayout;
import net.minecraft.core.*;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.*;
import net.minecraft.world.level.biome.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.*;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import java.util.*;
import java.util.concurrent.CompletableFuture;

public final class HollowChunkGenerator extends ChunkGenerator {
    static final MapCodec<HollowConfig> CONFIG=RecordCodecBuilder.mapCodec(i->i.group(
        Codec.INT.optionalFieldOf("base_y",64).forGetter(HollowConfig::base),
        Codec.INT.optionalFieldOf("gap",240).forGetter(HollowConfig::gap),
        Codec.DOUBLE.optionalFieldOf("city_1",.3).forGetter(HollowConfig::first),
        Codec.DOUBLE.optionalFieldOf("city_2",.4).forGetter(HollowConfig::second),
        Codec.DOUBLE.optionalFieldOf("city_3",.5).forGetter(HollowConfig::third),
        Codec.DOUBLE.optionalFieldOf("barrens",.10).forGetter(HollowConfig::barren),
        Codec.DOUBLE.optionalFieldOf("rock",.05).forGetter(HollowConfig::rock),
        Codec.DOUBLE.optionalFieldOf("abandoned_chance",.40).forGetter(HollowConfig::abandonedChance),
        Codec.DOUBLE.optionalFieldOf("wild_chest_chance",.03).forGetter(HollowConfig::wildChestChance),
        Codec.intRange(20,1000000).optionalFieldOf("snow_ticks",7200).forGetter(HollowConfig::snowTicks),
        Codec.intRange(20,1000000).optionalFieldOf("clear_ticks",2400).forGetter(HollowConfig::clearTicks)
    ).apply(i,HollowConfig::new));
    public static final MapCodec<HollowChunkGenerator> CODEC=RecordCodecBuilder.mapCodec(i->i.group(
        BiomeSource.CODEC.fieldOf("biome_source").forGetter(g->g.biomeSource),
        CONFIG.forGetter(g->g.cfg)).apply(i,HollowChunkGenerator::new));
    public final HollowConfig cfg;
    private volatile WorldLayout layout;
    public HollowChunkGenerator(BiomeSource b,HollowConfig cfg){
        super(b); this.cfg=cfg;
        if(!(b instanceof HollowBiomeSource))throw new IllegalArgumentException("Missing hollow_biomes");
    }
    public WorldLayout map(){return Objects.requireNonNull(layout,"Missing structure seed");}
    @Override public ChunkGeneratorStructureState createState(HolderLookup<StructureSet> sets,RandomState state,long seed){
        layout=new WorldLayout(seed,cfg);
        ((HollowBiomeSource)biomeSource).setLayout(layout);
        return super.createState(sets,state,seed);
    }
    @Override protected MapCodec<? extends ChunkGenerator> codec(){return CODEC;}
    @Override public CompletableFuture<ChunkAccess> fillFromNoise(Blender blender,RandomState state,StructureManager structures,ChunkAccess chunk){
        if(chunk.getMinBuildHeight()!=-64 || chunk.getMaxBuildHeight()<cfg.y(2)+184)
            throw new IllegalStateException("Use a new Hollow Frost world with the built-in hollowfrost:overworld dimension type");
        paint(chunk,map());
        return CompletableFuture.completedFuture(chunk);
    }
    public static void paint(ChunkAccess chunk,WorldLayout layout){
        var ctx=new ChunkContext(new ChunkWriter(chunk),layout,chunk.getPos().x,chunk.getPos().z);
        TerrainPainter.paint(ctx);
        WildernessPainter.paint(ctx);
        IndustrialCity.paint(ctx);
        Undercity.paint(ctx);
        new ShelterPainter(layout).paint(ctx);
    }
    @Override public void applyCarvers(WorldGenRegion r,long seed,RandomState rs,BiomeManager b,StructureManager m,ChunkAccess c,GenerationStep.Carving step){}
    @Override public void applyBiomeDecoration(WorldGenLevel l,ChunkAccess c,StructureManager m){}
    @Override public void buildSurface(WorldGenRegion r,StructureManager m,RandomState s,ChunkAccess c){}
    @Override public com.mojang.datafixers.util.Pair<BlockPos,Holder<net.minecraft.world.level.levelgen.structure.Structure>>
    findNearestMapStructure(net.minecraft.server.level.ServerLevel level,HolderSet<net.minecraft.world.level.levelgen.structure.Structure> targets,
                            BlockPos origin,int radius,boolean skipKnown){
        return Landmark.nearest(map(),targets,origin,radius);
    }
    @Override public void createStructures(RegistryAccess a,ChunkGeneratorStructureState s,StructureManager m,ChunkAccess c,StructureTemplateManager t){}
    @Override public void createReferences(WorldGenLevel l,StructureManager m,ChunkAccess c){}
    @Override public void spawnOriginalMobs(WorldGenRegion r){}
    @Override public int getBaseHeight(int x,int z,Heightmap.Types type,LevelHeightAccessor l,RandomState s) {
        for(int i=2;i>0;i--)if(map().hasDeck(x,z,i))return cfg.y(i)+map().relief(x,z,i,map().local(x,z))+1;
        return map().sample(x,z).groundY()+1;
    }
    @Override public NoiseColumn getBaseColumn(int x,int z,LevelHeightAccessor l,RandomState s){
        int low=l.getMinBuildHeight();
        BlockState[] a=new BlockState[l.getHeight()];
        Arrays.fill(a,Blocks.AIR.defaultBlockState());
        int base=map().sample(x,z).groundY();
        for(int i=low;i<=base;i++)a[i-low]=i==low?Palette.BEDROCK:i==base?Palette.SNOW_BLOCK:i<0?Palette.DEEPSLATE:Palette.STONE;
        for(int i=1;i<=2;i++)if(map().hasDeck(x,z,i)&&cfg.y(i)<l.getMaxBuildHeight())
            {
                int rise=map().relief(x,z,i,map().local(x,z));
                int top=cfg.y(i)+rise;
                a[top-low]=map().local(x,z).contains(x,z,i)?Palette.CONCRETE_GRAY:Palette.SNOW_BLOCK;
                for(int j=1;j<=Math.max(32,UpperWorks.depth(map(),x,z,i)+rise);j++)a[top-j-low]=UpperWorks.material(map(),x,z,i,j);
            }
        return new NoiseColumn(low,a);
    }
    @Override public int getSeaLevel(){return cfg.base()-1;}
    @Override public int getMinY(){return -64;}
    @Override public int getGenDepth(){return 2096;}
    @Override public int getSpawnHeight(LevelHeightAccessor l){return cfg.base()+3;}
    @Override public void addDebugScreenInfo(List<String> lines,RandomState state,BlockPos pos){}
}
