package dev.hollowfrost.world;
import dev.hollowfrost.HollowConfig;

import java.util.stream.Stream;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import dev.hollowfrost.world.layout.WorldLayout;
import dev.hollowfrost.world.layout.WorldLayout.BiomeKind;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;

import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeResolver;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;

/**
 * Biome source for the ruined overworld. It owns the five custom biomes of the mod and answers biome
 * queries with the same layout maths as the chunk generator, so biome borders always match the
 * terrain, the districts and the barrens.
 */
public final class HollowBiomeSource extends BiomeSource {
	public static final MapCodec<HollowBiomeSource> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
		Biome.CODEC.fieldOf("snowfield").forGetter(source -> source.snowfield),
		Biome.CODEC.fieldOf("barrens").forGetter(source -> source.barrens),
		Biome.CODEC.fieldOf("highland").forGetter(source -> source.highland),
		Biome.CODEC.fieldOf("district").forGetter(source -> source.district),
        Biome.CODEC.fieldOf("river").forGetter(source -> source.river)
	).apply(instance, HollowBiomeSource::new));

	private final Holder<Biome> snowfield;
	private final Holder<Biome> barrens;
	private final Holder<Biome> highland;
	private final Holder<Biome> district;
    private final Holder<Biome> river;
    // The same 16 horizontal quart samples recur through all 131 vertical sections.
    // Worker-local cache, reset on seed/column changes, with no world references.
    private static final class QuartCache {
        long seed;
        int x=Integer.MIN_VALUE,z;
        final BiomeKind[] kinds=new BiomeKind[16];
    }
    private final ThreadLocal<QuartCache> columns=ThreadLocal.withInitial(QuartCache::new);
	private volatile WorldLayout layout = new WorldLayout(0L, HollowConfig.DEFAULT);

	public HollowBiomeSource(Holder<Biome> snowfield, Holder<Biome> barrens, Holder<Biome> highland, Holder<Biome> district, Holder<Biome> river) {
        this.river=river;
		this.snowfield = snowfield;
		this.barrens = barrens;
		this.highland = highland;
		this.district = district;
	}

	public void setLayout(WorldLayout layout) {
		this.layout = layout;
	}

	@Override
	protected MapCodec<? extends BiomeSource> codec() {
		return CODEC;
	}

	@Override
	protected Stream<Holder<Biome>> collectPossibleBiomes() {
		return Stream.of(this.snowfield, this.barrens, this.highland, this.district,this.river);
	}

	@Override
	public Holder<Biome> getNoiseBiome(int quartX, int quartY, int quartZ, Climate.Sampler sampler) {
		WorldLayout m=layout;
        int x=quartX*4,z=quartZ*4;
        int height=quartY*4-m.sea();
        int layer=Math.floorDiv(height+13,m.settings().gap());
        if(layer>=0 && layer<3 && Math.abs(height-layer*m.settings().gap())<=13 &&
                (long)x*x+(long)z*z>135*135 && m.local(x,z).channel(x,z,layer,8))return river;
        QuartCache col=columns.get();
        if(col.seed!=m.seed() || col.x!=(quartX>>2) || col.z!=(quartZ>>2)){
            col.seed=m.seed();col.x=quartX>>2;col.z=quartZ>>2;
            java.util.Arrays.fill(col.kinds,null);
        }
        int i=(quartX&3)|((quartZ&3)<<2);
        if(col.kinds[i]==null)col.kinds[i]=m.biomeKindAt(x,z);
        return holderFor(col.kinds[i]);
	}

	/** Biome holder for a block column, based on the shared world layout. */
	public Holder<Biome> holderFor(int blockX, int blockZ) {
		return this.holderFor(this.layout.biomeKindAt(blockX, blockZ));
	}

	public Holder<Biome> holderFor(BiomeKind kind) {
		return switch (kind) {
			case BARRENS -> this.barrens;
			case HIGHLAND -> this.highland;
			case DISTRICT -> this.district;
			default -> this.snowfield;
		};
	}
}
