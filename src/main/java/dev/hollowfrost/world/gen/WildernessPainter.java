package dev.hollowfrost.world.gen;

import dev.hollowfrost.HollowConfig;
import dev.hollowfrost.ModLootTables;
import dev.hollowfrost.world.layout.PosHash;
import dev.hollowfrost.world.layout.WorldLayout;
import dev.hollowfrost.world.layout.WorldLayout.BiomeKind;
import dev.hollowfrost.world.layout.WorldLayout.Rng;
import dev.hollowfrost.world.layout.WorldLayout.TerrainSample;
import net.minecraft.core.Direction;

/**
 * Sparse surface details for the empty snow fields: dead trees, lonely relics, rare ice spikes and the
 * extremely rare wilderness supply cache that gives a long journey a purpose.
 */
public final class WildernessPainter {
	private static final int REGION_CHUNKS = 8;
	private static final int SALT_REGION = 301;

	private WildernessPainter() {
	}

	public static void paint(ChunkContext ctx) {
		if (ctx.district() != null || Math.hypot(ctx.minX(),ctx.minZ()) < 105) {
			// Districts paint their own buildings and rubble.
			return;
		}

		Rng rng = new Rng(ctx.layout().wildernessSeed(ctx.chunkX(), ctx.chunkZ()));

		if (rng.nextFloat() < 0.16F) {
			int count = 1 + rng.nextInt(3);

			for (int tree = 0; tree < count; tree++) {
				placeDeadTree(ctx, rng);
			}
		}

		if (rng.nextFloat() < 0.06F) {
			placeRelic(ctx, rng);
		}

		paintRegionalFeatures(ctx);
	}

	private static void placeDeadTree(ChunkContext ctx, Rng rng) {
		int x = ctx.minX() + 2 + rng.nextInt(11);
		int z = ctx.minZ() + 2 + rng.nextInt(11);
		TerrainSample sample = ctx.sample(x, z);

		if (sample.urban() || sample.biome() == BiomeKind.BARRENS || sample.groundY() <= ctx.layout().sea()) {
			return;
		}

		int groundY = sample.groundY();
		int height = 3 + rng.nextInt(4);
		ChunkWriter writer = ctx.writer();

		for (int y = 1; y <= height; y++) {
			writer.set(x, groundY + y, z, Palette.SPRUCE_LOG);
		}

		int branchY = groundY + Math.max(2, height - 2);

		switch (rng.nextInt(3)) {
			case 0 -> writer.set(x + 1, branchY, z, Palette.SPRUCE_STRIPPED_LOG);
			case 1 -> writer.set(x, branchY, z - 1, Palette.SPRUCE_STRIPPED_LOG);
			default -> {
				writer.set(x - 1, branchY, z, Palette.SPRUCE_LOG);
				writer.set(x - 1, branchY, z + 1, Palette.SPRUCE_STRIPPED_LOG);
			}
		}

		writer.snowLayer(x, groundY + height + 1, z, 1);
	}

	private static void placeRelic(ChunkContext ctx, Rng rng) {
		int x = ctx.minX() + 2 + rng.nextInt(10);
		int z = ctx.minZ() + 2 + rng.nextInt(10);
		TerrainSample sample = ctx.sample(x, z);

		if (sample.urban()) {
			return;
		}

		int groundY = sample.groundY();
		ChunkWriter writer = ctx.writer();

		switch (rng.nextInt(4)) {
			case 0 -> {
				// A lone concrete pillar, the last piece of a vanished overpass.
				for (int y = 1; y <= 6; y++) {
					writer.set(x, groundY + y, z, y == 6 ? Palette.CONCRETE_LIGHT : Palette.CONCRETE_GRAY);
				}

				writer.set(x, groundY + 7, z, Palette.IRON_BARS);
			}
			case 1 -> {
				// A road sign frame.
				writer.set(x, groundY + 1, z, Palette.IRON_BARS);
				writer.set(x, groundY + 2, z, Palette.IRON_BARS);
				writer.fill(x - 1, groundY + 3, z, x + 1, groundY + 3, z, Palette.CONCRETE_WHITE);
			}
			case 2 -> {
				// Collapsed wall stub.
				for (int dx = 0; dx < 5; dx++) {
					int height = 1 + (int) Math.floorMod(PosHash.hash(ctx.layout().seed() ^ 41L, x + dx, z, 181), 3L);

					for (int y = 1; y <= height; y++) {
						writer.set(x + dx, groundY + y, z, Palette.wall(PosHash.hash(ctx.layout().seed() ^ 43L, x + dx, z, 183)));
					}
				}
			}
			default -> {
				// A rusted pipe and a scrap heap.
				for (int dx = 0; dx < 4; dx++) {
					writer.set(x + dx, groundY + 1, z, Palette.COPPER_OXIDIZED);
				}

				writer.rubble(x + 1, groundY + 2, z, PosHash.hash(ctx.layout().seed() ^ 47L, x, z, 187));
				writer.rubble(x + 3, groundY + 2, z + 1, PosHash.hash(ctx.layout().seed() ^ 49L, x, z, 189));
			}
		}
	}

	// ---------------------------------------------------------------------------------------------
	// Regional rarities: one feature at most per 128x128 block region
	// ---------------------------------------------------------------------------------------------

	private static void paintRegionalFeatures(ChunkContext ctx) {
		int regionX = Math.floorDiv(ctx.chunkX(), REGION_CHUNKS);
		int regionZ = Math.floorDiv(ctx.chunkZ(), REGION_CHUNKS);
		long regionSeed = ctx.layout().noise().hash(regionX, regionZ, SALT_REGION);

		int chosenChunkX = regionX * REGION_CHUNKS + (int) Math.floorMod(regionSeed, REGION_CHUNKS);
		int chosenChunkZ = regionZ * REGION_CHUNKS + (int) Math.floorMod(regionSeed >>> 8, REGION_CHUNKS);
		boolean chosen = ctx.chunkX() == chosenChunkX && ctx.chunkZ() == chosenChunkZ;

		if (!chosen) {
			return;
		}

		Rng rng = new Rng(regionSeed ^ 0x0A0B0C0D0E0F1011L);
		double roll = rng.nextDouble();

		if (roll < ctx.layout().settings().wildChestChance()) {
			placeWildernessCache(ctx);
		} else if (roll < ctx.layout().settings().wildChestChance() + 0.30) {
			placeIceSpikes(ctx);
		}
	}

	private static void placeWildernessCache(ChunkContext ctx) {
		Rng rng = new Rng(ctx.layout().wildernessSeed(ctx.chunkX(), ctx.chunkZ()));
		int x = ctx.minX() + 4 + rng.nextInt(8);
		int z = ctx.minZ() + 4 + rng.nextInt(8);
		TerrainSample sample = ctx.sample(x, z);

		if (sample.urban()) {
			return;
		}

		int groundY = sample.groundY();
        ChunkWriter writer = ctx.writer();
        writer.fill(x,groundY-2,z,x+4,groundY,z+3,Palette.STONE_BRICK);

		// A half collapsed concrete lean-to with a chest inside.
		writer.walls(x, groundY + 1, z, x + 4, groundY + 3, z + 3, Palette.CONCRETE_LIGHT);
		writer.fillAir(x + 1, groundY + 1, z + 1, x + 3, groundY + 2, z + 2);
		writer.fillAir(x, groundY + 1, z + 2, x, groundY + 2, z + 2);
		writer.fillAir(x + 1, groundY + 3, z + 1, x + 2, groundY + 3, z + 1);
		writer.chest(x + 3, groundY + 1, z + 2, Direction.WEST, ModLootTables.WILDERNESS_CACHE, PosHash.hash(ctx.layout().seed() ^ 53L, x, groundY, z, 193));
		writer.rubble(x + 1, groundY + 1, z + 1, PosHash.hash(ctx.layout().seed() ^ 59L, x, z, 197));
		writer.snowLayer(x + 2, groundY + 1, z + 2, 1);
	}

	private static void placeIceSpikes(ChunkContext ctx) {
		Rng rng = new Rng(ctx.layout().wildernessSeed(ctx.chunkZ(), ctx.chunkX()) ^ 0x1234567890ABCDEFL);
		int centerX = ctx.minX() + 8;
		int centerZ = ctx.minZ() + 8;
		TerrainSample sample = ctx.sample(centerX, centerZ);

		if (sample.biome() != BiomeKind.SNOWFIELD) {
			return;
		}

		int groundY = sample.groundY();
		int spikes = 3 + rng.nextInt(4);

		for (int spike = 0; spike < spikes; spike++) {
			int x = centerX + rng.nextInt(9) - 4;
			int z = centerZ + rng.nextInt(9) - 4;
			int height = 3 + rng.nextInt(6);
			int localGround = ctx.sample(x, z).groundY();

			for (int y = 1; y <= height; y++) {
				int radius = Math.max(0, (height - y) / 3);

				for (int dx = -radius; dx <= radius; dx++) {
					for (int dz = -radius; dz <= radius; dz++) {
						ctx.writer().set(x + dx, localGround + y, z + dz, y == height ? Palette.BLUE_ICE : Palette.PACKED_ICE);
					}
				}
			}
		}
	}
}
