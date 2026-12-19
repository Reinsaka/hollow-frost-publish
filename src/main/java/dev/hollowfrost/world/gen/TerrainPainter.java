package dev.hollowfrost.world.gen;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.PalettedContainer;
import dev.hollowfrost.world.layout.WorldLayout;
import dev.hollowfrost.world.layout.WorldLayout.BiomeKind;
import dev.hollowfrost.world.layout.WorldLayout.Rng;
import dev.hollowfrost.world.layout.WorldLayout.TerrainSample;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Fills the terrain of a chunk: bedrock, stone, the surface materials of each biome, frozen ponds and
 * the scattered ore veins that replace the removed vanilla ore generation.
 */
public final class TerrainPainter {
	private static final int MIN_SURFACE_DEPTH = 3;

	private TerrainPainter() {
	}

	public static void paint(ChunkContext ctx) {
		ChunkWriter writer = ctx.writer();
        int firstUnfilled=copyStrata(ctx);

		for (int z = ctx.minZ(); z <= ctx.maxZ(); z++) {
			for (int x = ctx.minX(); x <= ctx.maxX(); x++) {
				paintColumn(ctx, writer, x, z,firstUnfilled);
			}
		}

		paintOres(ctx);
	}

	private static void paintColumn(ChunkContext ctx, ChunkWriter writer, int x, int z,int firstUnfilled) {
		TerrainSample sample = ctx.sample(x, z);
		int top = sample.groundY();
		int minY = writer.chunk().getMinBuildHeight();
		long columnHash = ctx.layout().noise().hash(x, z, 71);

		// Bedrock floor.
		writer.set(x, minY, z, Palette.BEDROCK);

		for (int y = minY + 1; y <= minY + 3; y++) {
			writer.set(x, y, z, ((columnHash >>> (y * 5)) & 3L) == 0L ? Palette.BEDROCK : Palette.DEEPSLATE);
		}

		var basin=ctx.basin();
        boolean frozenPond = top==basin.level() && basin.shore(ctx.layout().noise(),x,z)<=0;
		int ground = top;

		// Deep stone body, written straight into the sections: it can never be the surface block.
		fillStoneBody(writer,x,z,-49,minY+4,columnHash);
        fillStoneBody(writer,x,z,ground-MIN_SURFACE_DEPTH,firstUnfilled,columnHash);

		BlockState subsurface = subsurfaceFor(sample, columnHash);
		BlockState surface = surfaceFor(ctx, sample, x, z, columnHash);

		for (int y = Math.max(minY + 4, ground - MIN_SURFACE_DEPTH); y < ground; y++) {
			writer.set(x, y, z, subsurface);
		}

		if (frozenPond) {
			paintPond(writer,x,z,top,Math.clamp(1+(int)(-basin.shore(ctx.layout().noise(),x,z)*.65),1,6),columnHash);
			return;
		}

		writer.set(x, ground, z, surface);

		// Wind blown snow drifts on top of the open snow fields.
		if (sample.biome() == BiomeKind.SNOWFIELD && ctx.layout().noise().value(x/13.,z/34.,615) > -.1) {
			writer.snowLayer(x, ground + 1, z, 1 + (int) ((columnHash >>> 20) & 1L));
		}

		if (sample.biome() == BiomeKind.BARRENS && ((columnHash >>> 14) & 31L) == 0L) {
			writer.set(x, ground + 1, z, Palette.DEAD_BUSH);
		}

		if (sample.biome() == BiomeKind.HIGHLAND && sample.mountain() > 0.55 && ((columnHash >>> 16) & 7L) == 0L) {
			writer.set(x, ground + 1, z, Palette.SNOW_BLOCK);
		}
	}

	private static void fillStoneBody(ChunkWriter writer, int x, int z, int fromY, int toY, long columnHash) {
		int y0 = Math.max(toY, writer.chunk().getMinBuildHeight() + 4);
		int y1 = Math.min(fromY, writer.chunk().getMaxBuildHeight() - 1);

		writer.deepColumn(x, z, y0, y1, y -> {
			if (y < 0) {
				return ((y * 31 + x * 17 + z * 7) & 15) == 0 ? Palette.TUFF : Palette.DEEPSLATE;
			}

			return ((y * 13 + x * 31 + z * 17) & 31) == 0 ? Palette.ANDESITE : Palette.STONE;
		});
	}

	private static BlockState subsurfaceFor(TerrainSample sample, long hash) {
		return switch (sample.biome()) {
			case SNOWFIELD -> (hash & 3L) == 0L ? Palette.TUFF : Palette.ANDESITE;
			case BARRENS -> (hash & 1L) == 0L ? Palette.GRAVEL : Palette.TUFF;
			case HIGHLAND -> (hash & 1L) == 0L ? Palette.GRAVEL : Palette.STONE;
			case DISTRICT -> (hash & 3L) == 0L ? Palette.GRAVEL : Palette.STONE;
		};
	}

	private static BlockState surfaceFor(ChunkContext ctx, TerrainSample sample, int x, int z, long hash) {
		int variant = (int) Math.floorMod(hash, 7L);

		return switch (sample.biome()) {
			case SNOWFIELD -> variant == 0 && ((hash >>> 8) & 3L) == 0L ? Palette.PACKED_ICE : Palette.SNOW_BLOCK;
			case BARRENS -> switch (variant) {
				case 0, 1 -> Palette.GRAVEL;
				case 2 -> Palette.TUFF;
				case 3 -> Palette.ANDESITE;
				default -> Palette.TUFF;
			};
			case HIGHLAND -> {
				if (sample.mountain() > 0.60 && ((hash >>> 9) & 3L) == 0L) {
					yield Palette.SNOW_BLOCK;
				}

				yield switch (variant) {
					case 0, 1 -> Palette.STONE;
					case 2 -> Palette.GRAVEL;
					case 3 -> Palette.CALCITE;
					default -> Palette.ANDESITE;
				};
			}
			case DISTRICT -> Palette.pavement(hash >>> 4);
		};
	}

	private static void paintPond(ChunkWriter writer,int x,int z,int top,int depth,long hash) {
        writer.set(x,top-depth,z,Palette.TUFF);
        if(depth>1)writer.fill(x,top-depth+1,z,x,top-1,z,Palette.WATER);
        writer.set(x,top,z,(hash&3)==0?Palette.PACKED_ICE:Palette.ICE);
    }

    // Only the 4-bit indices are reusable. In 1.21.1 LinearPalette.copy retains
    // the old resize handler. A section that adds a 17th state needs its own handler.
    private record Rock(net.minecraft.util.BitStorage indices, java.util.List<BlockState> states){
        PalettedContainer<BlockState> create(){
            var registry=Block.BLOCK_STATE_REGISTRY;
            var strategy=PalettedContainer.Strategy.SECTION_STATES;
            return new PalettedContainer<>(registry,strategy,strategy.getConfiguration(registry,4),
                indices.copy(),states);
        }
    }
    private static Rock rock(int offset,boolean deep){
        var indices=new net.minecraft.util.SimpleBitStorage(4,4096);
        for(int y=0;y<16;y++)for(int z=0;z<16;z++)for(int x=0;x<16;x++){
            if(deep?((y*31+x*17+z*7)&15)==0:((y*13+x*31+z*17+offset)&31)==0)
                indices.set(PalettedContainer.Strategy.SECTION_STATES.getIndex(x,y,z),1);
        }
        return new Rock(indices,deep?java.util.List.of(Palette.DEEPSLATE,Palette.TUFF)
                :java.util.List.of(Palette.STONE,Palette.ANDESITE));
    }
    private static final Rock DEEP=rock(0,true),EVEN=rock(0,false),ODD=rock(16,false);
    private static int copyStrata(ChunkContext c){
        var ch=c.writer().chunk();
        int limit=c.layout().settings().base()-10-MIN_SURFACE_DEPTH;
        int base=-48;
        for(;base+15<limit;base+=16){
            int idx=ch.getSectionIndex(base);
            var old=ch.getSection(idx);
            if(!old.hasOnlyAir())break;
            var source=base<0?DEEP:((base+c.minX()+c.minZ())&16)==0?EVEN:ODD;
            ch.getSections()[idx]=new LevelChunkSection(source.create(),old.getBiomes());
        }
        return base;
    }

    /**
	 * Deterministic ore veins. Vanilla ore features are not used at all, so this is the only source of
	 * coal, copper, iron and the rarer deep materials in the world.
	 */
	private static void paintOres(ChunkContext ctx) {
		ChunkWriter writer = ctx.writer();
		Rng rng = new Rng(ctx.layout().oreSeed(ctx.chunkX(), ctx.chunkZ()));

		for (int vein = 0; vein < 3; vein++) {
			int x = ctx.minX() + rng.nextInt(16);
			int z = ctx.minZ() + rng.nextInt(16);
			boolean deep = rng.nextFloat() < 0.35F;
			int y = deep ? -52 + rng.nextInt(48) : 6 + rng.nextInt(52);
			double roll = rng.nextDouble();
			BlockState ore;
			int size = 1 + rng.nextInt(2);

			if (deep) {
				if (roll < 0.34) {
					ore = Palette.DEEPSLATE_COAL_ORE;
				} else if (roll < 0.58) {
					ore = Palette.DEEPSLATE_COPPER_ORE;
				} else if (roll < 0.80) {
					ore = Palette.DEEPSLATE_IRON_ORE;
				} else if (roll < 0.94) {
					ore = Palette.DEEPSLATE_REDSTONE_ORE;
				} else if (roll < 0.995) {
					ore = Palette.DEEPSLATE_GOLD_ORE;
				} else {
					ore = Palette.DEEPSLATE_IRON_ORE;
				}
			} else if (roll < 0.42) {
				ore = Palette.COAL_ORE;
			} else if (roll < 0.68) {
				ore = Palette.COPPER_ORE;
			} else if (roll < 0.88) {
				ore = Palette.IRON_ORE;
			} else if (roll < 0.97) {
				ore = Palette.REDSTONE_ORE;
			} else {
				ore = Palette.GOLD_ORE;
			}

			placeVein(writer, x, y, z, size, ore);
		}
	}

	private static void placeVein(ChunkWriter writer, int centerX, int centerY, int centerZ, int size, BlockState ore) {
		for (int dx = -size; dx <= size; dx++) {
			for (int dy = -size; dy <= size; dy++) {
				for (int dz = -size; dz <= size; dz++) {
					if (dx * dx + dy * dy + dz * dz > size * size) {
						continue;
					}

					int x = centerX + dx;
					int y = centerY + dy;
					int z = centerZ + dz;

					if (!writer.contains(x, z)) {
						continue;
					}

					BlockState current = writer.get(x, y, z);

					if (current == Palette.STONE || current == Palette.DEEPSLATE || current == Palette.ANDESITE || current == Palette.TUFF) {
						writer.set(x, y, z, ore);
					}
				}
			}
		}
	}
}
