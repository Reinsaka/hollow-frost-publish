package dev.hollowfrost.world.gen;

import dev.hollowfrost.HollowConfig;
import dev.hollowfrost.ModLootTables;
import dev.hollowfrost.world.layout.PosHash;
import dev.hollowfrost.world.layout.WorldLayout;
import dev.hollowfrost.world.layout.WorldLayout.BiomeKind;
import dev.hollowfrost.world.layout.WorldLayout.Rng;
import dev.hollowfrost.world.layout.WorldLayout.TerrainSample;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;

/**
 * The isolated ruined shelter the player starts in. It guarantees a safe, lit spawn, a bed, basic
 * supplies and - in the immediate surroundings - the resources a player needs to start out: dead
 * timber, stone, coal, a little iron and frozen water.
 */
public final class ShelterPainter {
	public static final int SPAWN_X = 0;
	private final int FLOOR_Y;
    private final long seed;
    public ShelterPainter(WorldLayout map) { FLOOR_Y=map.settings().base()+2; seed=map.seed(); }
	public static final int SPAWN_Z = 0;
	public static final float SPAWN_YAW = 180.0F;


	private static final int MIN_X = -6;
	private static final int MAX_X = 6;
	private static final int MIN_Z = -8;
	private static final int MAX_Z = 4;


	private static final int AREA_RADIUS = 84;



	public static boolean affectsChunk(ChunkContext ctx) {
		return ctx.writer().intersects(SPAWN_X - AREA_RADIUS, SPAWN_Z - AREA_RADIUS, SPAWN_X + AREA_RADIUS, SPAWN_Z + AREA_RADIUS);
	}

	public void paint(ChunkContext ctx) {
		if (!affectsChunk(ctx)) {
			return;
		}

		buildShelter(ctx.writer());
		buildPath(ctx.writer());
		buildWoodPile(ctx.writer());
		buildOutcrop(ctx);
		buildFrozenPond(ctx.writer());
		buildDeadTrees(ctx);
	}

	public BlockPos spawnPosition() {
		return new BlockPos(SPAWN_X, FLOOR_Y + 1, SPAWN_Z);
	}

	// ---------------------------------------------------------------------------------------------
	// Shelter
	// ---------------------------------------------------------------------------------------------

	private void buildShelter(ChunkWriter writer) {
        int ROOF_Y=FLOOR_Y+6, WALL_TOP=FLOOR_Y+5;
		// Clear the interior and give it a solid floor.
		writer.fillAir(MIN_X + 1, FLOOR_Y + 1, MIN_Z + 1, MAX_X - 1, ROOF_Y + 1, MAX_Z - 1);
		writer.fill(MIN_X + 1, FLOOR_Y, MIN_Z + 1, MAX_X - 1, FLOOR_Y, MAX_Z - 1, Palette.STONE_BRICK);

		// Walls.
		BlockState wall = Palette.CONCRETE_LIGHT;
		BlockState accent = Palette.CONCRETE_GRAY;
		writer.fill(MIN_X, FLOOR_Y + 1, MIN_Z, MAX_X, WALL_TOP, MIN_Z, wall);
		writer.fill(MIN_X, FLOOR_Y + 1, MAX_Z, MAX_X, WALL_TOP, MAX_Z, wall);
		writer.fill(MIN_X, FLOOR_Y + 1, MIN_Z, MIN_X, WALL_TOP, MAX_Z, wall);
		writer.fill(MAX_X, FLOOR_Y + 1, MIN_Z, MAX_X, WALL_TOP, MAX_Z, wall);

		// Doorway facing south.
		writer.fillAir(SPAWN_X - 1, FLOOR_Y + 1, MAX_Z, SPAWN_X, FLOOR_Y + 3, MAX_Z);

		// Window slits.
		for (int x = MIN_X + 2; x <= MAX_X - 2; x += 3) {
			writer.set(x, FLOOR_Y + 3, MIN_Z, Palette.GLASS_PANE_GRAY);
			writer.set(x, FLOOR_Y + 4, MIN_Z, Palette.GLASS_PANE_GRAY);
		}

		for (int z = MIN_Z + 2; z <= MAX_Z - 2; z += 3) {
			writer.set(MIN_X, FLOOR_Y + 3, z, Palette.GLASS_PANE_GRAY);
			writer.set(MAX_X, FLOOR_Y + 3, z, Palette.GLASS_PANE_GRAY);
		}

		// Roof with a hole above the campfire and a collapsed corner.
		writer.fill(MIN_X, ROOF_Y, MIN_Z, MAX_X, ROOF_Y, MAX_Z, accent);
		writer.fillAir(MIN_X, ROOF_Y, MIN_Z, MIN_X + 2, ROOF_Y, MIN_Z + 2);
		writer.fillAir(MAX_X - 1, ROOF_Y, MAX_Z - 2, MAX_X, ROOF_Y, MAX_Z);
		writer.fillAir(4, ROOF_Y, 2, 4, ROOF_Y, 2);
		writer.fill(MIN_X, ROOF_Y + 1, MIN_Z, MAX_X, ROOF_Y + 1, MIN_Z, accent);
		writer.fill(MIN_X, ROOF_Y + 1, MAX_Z, MIN_X + 3, ROOF_Y + 1, MAX_Z, accent);

		// An open skylight keeps vanilla's spawn heightmap inside the shelter.
        writer.fillAir(-1,ROOF_Y,-1,1,ROOF_Y+1,1);
        // Interior: bed, chest, workbench, furnace, campfire.
		writer.set(-4, FLOOR_Y + 1, -5, Palette.bed(Direction.SOUTH, BedPart.FOOT));
		writer.set(-4, FLOOR_Y + 1, -4, Palette.bed(Direction.SOUTH, BedPart.HEAD));
		writer.chest(4, FLOOR_Y + 1, -5, Direction.WEST, ModLootTables.SHELTER_SUPPLY, PosHash.hash(seed ^ 0L, SPAWN_X, FLOOR_Y, SPAWN_Z, 131));
		writer.set(3, FLOOR_Y + 1, -5, Palette.CRAFTING_TABLE);
		writer.set(2, FLOOR_Y + 1, -5, Palette.FURNACE);
		writer.set(4, FLOOR_Y + 1, 2, Palette.CAMPFIRE);
		writer.set(4, FLOOR_Y + 4, 1, Palette.LANTERN);
        writer.set(4, FLOOR_Y + 3, 1, Palette.IRON_BARS);

		// Snow that has blown in through the broken roof.
		writer.set(MIN_X + 1, FLOOR_Y + 1, MIN_Z + 1, Palette.SNOW_BLOCK);
		writer.snowLayer(MIN_X + 2, FLOOR_Y + 1, MIN_Z + 1, 2);
		writer.snowLayer(MIN_X + 1, FLOOR_Y + 1, MIN_Z + 2, 1);
		writer.set(MIN_X + 3, FLOOR_Y + 1, MIN_Z + 1, Palette.COBBLESTONE);

		// Insulated doorway, remaining intake pipe and shutter.
        writer.fill(-3,FLOOR_Y+1,3,-3,FLOOR_Y+4,3,IndustrialCity.IRON);
        writer.fill(2,FLOOR_Y+1,3,2,FLOOR_Y+4,3,IndustrialCity.IRON);
        writer.fill(-3,FLOOR_Y+4,3,2,FLOOR_Y+4,3,IndustrialCity.RUST);
        writer.set(-2,FLOOR_Y+3,3,IndustrialCity.LIGHT);
        writer.fill(-5,FLOOR_Y+4,-6,-5,FLOOR_Y+4,2,Palette.COPPER_WEATHERED);
        writer.fill(-5,FLOOR_Y+1,2,-5,FLOOR_Y+4,2,Palette.COPPER_WEATHERED);
        writer.fill(-5,FLOOR_Y+1,0,-4,FLOOR_Y+2,0,Palette.SPRUCE_PLANKS);
        writer.set(-4,FLOOR_Y+3,0,Palette.LANTERN);
        // Porch: steps and a lantern post.
		writer.set(SPAWN_X - 2, FLOOR_Y + 1, MAX_Z + 2, Palette.SMOOTH_STONE_SLAB);
		writer.set(SPAWN_X + 1, FLOOR_Y + 1, MAX_Z + 2, Palette.SMOOTH_STONE_SLAB);
		writer.set(SPAWN_X + 3, FLOOR_Y + 1, MAX_Z + 1, Palette.IRON_BARS);
		writer.set(SPAWN_X + 3, FLOOR_Y + 2, MAX_Z + 1, Palette.IRON_BARS);
		writer.set(SPAWN_X + 3, FLOOR_Y + 3, MAX_Z + 1, Palette.LANTERN);
		writer.set(SPAWN_X - 4, FLOOR_Y + 1, MAX_Z + 1, Palette.BARREL);
		writer.set(SPAWN_X - 5, FLOOR_Y + 1, MAX_Z + 1, Palette.BARREL);
	}

	private void buildPath(ChunkWriter writer) {
		int pathZ = MAX_Z + 2;

		for (int z = pathZ; z <= pathZ + 34; z++) {
			for (int x = SPAWN_X - 1; x <= SPAWN_X + 1; x++) {
				long hash = PosHash.hash(seed ^ 7L, x, z, 141);
				writer.set(x, FLOOR_Y, z, Math.floorMod(hash, 3L) == 0L ? Palette.GRAVEL : Palette.ANDESITE);
			}
		}

		for (int z = pathZ + 8; z <= pathZ + 32; z += 12) {
			writer.set(SPAWN_X + 2, FLOOR_Y + 1, z, Palette.IRON_BARS);
			writer.set(SPAWN_X + 2, FLOOR_Y + 2, z, Palette.LANTERN);
		}
	}

	private void buildWoodPile(ChunkWriter writer) {
		for (int x = 8; x <= 10; x++) {
			for (int z = 1; z <= 3; z++) {
				writer.set(x, FLOOR_Y + 1, z, Palette.SPRUCE_LOG);
			}
		}

		writer.set(8, FLOOR_Y + 2, 1, Palette.SPRUCE_LOG);
		writer.set(9, FLOOR_Y + 2, 1, Palette.SPRUCE_STRIPPED_LOG);
		writer.set(9, FLOOR_Y + 2, 2, Palette.SPRUCE_LOG);
		writer.set(10, FLOOR_Y + 2, 3, Palette.SPRUCE_STRIPPED_LOG);
		writer.set(10, FLOOR_Y + 3, 2, Palette.SPRUCE_LOG);
	}

	private void buildOutcrop(ChunkContext ctx) {
		ChunkWriter writer = ctx.writer();
		int centerX = 30;
		int centerZ = -18;
		int radius = 8;

		if (!writer.intersects(centerX - radius, centerZ - radius, centerX + radius, centerZ + radius)) {
			return;
		}

		for (int dx = -radius; dx <= radius; dx++) {
			for (int dz = -radius; dz <= radius; dz++) {
				double distance = Math.sqrt(dx * dx + dz * dz);

				if (distance > radius) {
					continue;
				}

				int height = (int) Math.round((radius - distance) * 0.55);
				long hash = PosHash.hash(seed ^ 17L, centerX + dx, centerZ + dz, 151);

				for (int y = 0; y <= height; y++) {
					BlockState state = y == height ? Palette.ANDESITE : Palette.STONE;

					// Exposed coal and a little iron so the player can start out.
					if (Math.floorMod(hash, 13L) == 0L && y >= height - 1) {
						state = Palette.COAL_ORE;
					} else if (Math.floorMod(hash, 41L) == 0L) {
						state = Palette.IRON_ORE;
					} else if (y == 0 && Math.floorMod(hash, 5L) == 0L) {
						state = Palette.GRAVEL;
					}

					writer.set(centerX + dx, FLOOR_Y + 1 + y, centerZ + dz, state);
				}

				if (height == 0) {
					writer.snowLayer(centerX + dx, FLOOR_Y + 1, centerZ + dz, 1);

					if (Math.floorMod(hash, 7L) == 0L) {
						writer.set(centerX + dx, FLOOR_Y + 1, centerZ + dz, Palette.DEAD_BUSH);
					}
				}
			}
		}
	}

	private void buildFrozenPond(ChunkWriter writer) {
		int centerX = -30;
		int centerZ = 24;
		int radius = 9;

		if (!writer.intersects(centerX - radius - 2, centerZ - radius - 2, centerX + radius + 2, centerZ + radius + 2)) {
			return;
		}

		for (int dx = -radius - 1; dx <= radius + 1; dx++) {
			for (int dz = -radius - 1; dz <= radius + 1; dz++) {
				double distance = Math.sqrt(dx * dx + dz * dz);
				int x = centerX + dx;
				int z = centerZ + dz;
				long hash = PosHash.hash(seed ^ 23L, x, z, 161);

				if (distance > radius) {
					// Rim of packed snow.
					if (distance <= radius + 1.0) {
						writer.set(x, FLOOR_Y, z, Palette.SNOW_BLOCK);

						if (Math.floorMod(hash, 6L) == 0L) {
							writer.set(x, FLOOR_Y + 1, z, Palette.PACKED_ICE);
						}
					}

					continue;
				}

				writer.set(x, FLOOR_Y, z, Math.floorMod(hash, 5L) == 0L ? Palette.PACKED_ICE : Palette.ICE);
				writer.set(x, FLOOR_Y - 1, z, Palette.WATER);
				writer.set(x, FLOOR_Y - 2, z, Palette.WATER);
				int depth=distance<=radius-1?10:3;
                writer.fill(x,FLOOR_Y-depth+1,z,x,FLOOR_Y-2,z,Palette.WATER);
                writer.set(x,FLOOR_Y-depth,z,Palette.GRAVEL);
				writer.markFluid(x, FLOOR_Y - 1, z);
			}
		}
	}

	private void buildDeadTrees(ChunkContext ctx) {
		int[][] trees = {{14, -14}, {-16, -11}, {19, 11}, {-19, 15}, {11, -27}, {-12, -30}, {24, 30}};

		for (int[] tree : trees) {
			int x = tree[0];
			int z = tree[1];

			if (!ctx.writer().intersects(x - 2, z - 2, x + 2, z + 2)) {
				continue;
			}

			TerrainSample sample = ctx.sample(x, z);

			if (sample.biome() == BiomeKind.BARRENS || sample.groundY() < FLOOR_Y - 3) {
				continue;
			}

			Rng rng = new Rng(PosHash.hash(seed ^ 31L, x, z, 171));
			int groundY = sample.groundY();
			int height = 3 + rng.nextInt(4);

			for (int y = 1; y <= height; y++) {
				ctx.writer().set(x, groundY + y, z, Palette.SPRUCE_LOG);
			}

			int branchY = groundY + Math.max(2, height - 2);

			if (rng.nextBoolean()) {
				ctx.writer().set(x + 1, branchY, z, Palette.SPRUCE_LOG);
				ctx.writer().set(x + 2, branchY, z, Palette.SPRUCE_STRIPPED_LOG);
			} else {
				ctx.writer().set(x, branchY, z + 1, Palette.SPRUCE_LOG);
				ctx.writer().set(x, branchY, z + 2, Palette.SPRUCE_STRIPPED_LOG);
			}

			ctx.writer().snowLayer(x, groundY + height + 1, z, 1);
		}
	}
}
