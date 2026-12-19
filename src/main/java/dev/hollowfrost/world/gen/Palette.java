package dev.hollowfrost.world.gen;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;

/**
 * The cold, grey palette of the dead world. Only vanilla blocks are used; the variety comes from
 * weathered concrete, cracked masonry, oxidised copper, iron and glass in cold hues.
 */
public final class Palette {
	private Palette() {
	}

	// --- ground --------------------------------------------------------------------------------
	public static final BlockState BEDROCK = Blocks.BEDROCK.defaultBlockState();
	public static final BlockState STONE = Blocks.STONE.defaultBlockState();
	public static final BlockState DEEPSLATE = Blocks.DEEPSLATE.defaultBlockState();
	public static final BlockState TUFF = Blocks.TUFF.defaultBlockState();
	public static final BlockState GRAVEL = Blocks.GRAVEL.defaultBlockState();
	public static final BlockState DIRT = Blocks.DIRT.defaultBlockState();
	public static final BlockState COARSE_DIRT = Blocks.COARSE_DIRT.defaultBlockState();
	public static final BlockState SNOW_BLOCK = Blocks.SNOW_BLOCK.defaultBlockState();
	public static final BlockState ICE = Blocks.ICE.defaultBlockState();
	public static final BlockState PACKED_ICE = Blocks.PACKED_ICE.defaultBlockState();
	public static final BlockState BLUE_ICE = Blocks.BLUE_ICE.defaultBlockState();
	public static final BlockState WATER = Blocks.WATER.defaultBlockState();
	public static final BlockState ANDESITE = Blocks.ANDESITE.defaultBlockState();
	public static final BlockState CALCITE = Blocks.CALCITE.defaultBlockState();
	public static final BlockState DEAD_BUSH = Blocks.DEAD_BUSH.defaultBlockState();
	public static final BlockState COBWEB = Blocks.COBWEB.defaultBlockState();

	// --- concrete and masonry ------------------------------------------------------------------
	public static final BlockState CONCRETE_LIGHT = Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState();
	public static final BlockState CONCRETE_GRAY = Blocks.GRAY_CONCRETE.defaultBlockState();
	public static final BlockState CONCRETE_DARK = Blocks.BLACK_CONCRETE.defaultBlockState();
	public static final BlockState CONCRETE_WHITE = Blocks.WHITE_CONCRETE.defaultBlockState();
	public static final BlockState CONCRETE_GRAY_POWDER = Blocks.GRAY_CONCRETE_POWDER.defaultBlockState();
	public static final BlockState STONE_BRICK = Blocks.STONE_BRICKS.defaultBlockState();
	public static final BlockState STONE_BRICK_CRACKED = Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
	public static final BlockState STONE_BRICK_CHISELED = Blocks.CHISELED_STONE_BRICKS.defaultBlockState();
	public static final BlockState STONE_BRICK_MOSSY = Blocks.MOSSY_STONE_BRICKS.defaultBlockState();
	public static final BlockState COBBLESTONE = Blocks.COBBLESTONE.defaultBlockState();
	public static final BlockState SMOOTH_STONE = Blocks.SMOOTH_STONE.defaultBlockState();
	public static final BlockState POLISHED_ANDESITE = Blocks.POLISHED_ANDESITE.defaultBlockState();
	public static final BlockState TUFF_BRICK = Blocks.TUFF_BRICKS.defaultBlockState();
	public static final BlockState DEEPSLATE_TILE = Blocks.DEEPSLATE_TILES.defaultBlockState();
	public static final BlockState DEEPSLATE_BRICK = Blocks.DEEPSLATE_BRICKS.defaultBlockState();
	public static final BlockState DEEPSLATE_COBBLE = Blocks.COBBLED_DEEPSLATE.defaultBlockState();
	public static final BlockState STONE_BRICK_SLAB = Blocks.STONE_BRICK_SLAB.defaultBlockState();
	public static final BlockState SMOOTH_STONE_SLAB = Blocks.SMOOTH_STONE_SLAB.defaultBlockState();

	// --- metal ---------------------------------------------------------------------------------
	public static final BlockState IRON_BLOCK = Blocks.IRON_BLOCK.defaultBlockState();
	public static final BlockState IRON_BARS = Blocks.IRON_BARS.defaultBlockState();
	public static final BlockState CHAIN = Blocks.CHAIN.defaultBlockState();
	public static final BlockState COPPER = Blocks.COPPER_BLOCK.defaultBlockState();
	public static final BlockState COPPER_EXPOSED = Blocks.EXPOSED_COPPER.defaultBlockState();
	public static final BlockState COPPER_WEATHERED = Blocks.WEATHERED_COPPER.defaultBlockState();
	public static final BlockState COPPER_OXIDIZED = Blocks.OXIDIZED_COPPER.defaultBlockState();
	public static final BlockState LANTERN = Blocks.LANTERN.defaultBlockState();
	public static final BlockState RAIL = Blocks.RAIL.defaultBlockState();
	public static final BlockState POWERED_RAIL = Blocks.POWERED_RAIL.defaultBlockState();

	// --- glass ---------------------------------------------------------------------------------
	public static final BlockState GLASS = Blocks.GLASS.defaultBlockState();
	public static final BlockState GLASS_PANE = Blocks.GLASS_PANE.defaultBlockState();
	public static final BlockState GLASS_PANE_GRAY = Blocks.GRAY_STAINED_GLASS_PANE.defaultBlockState();
	public static final BlockState TINTED_GLASS = Blocks.TINTED_GLASS.defaultBlockState();

	// --- wood ----------------------------------------------------------------------------------
	public static final BlockState SPRUCE_PLANKS = Blocks.SPRUCE_PLANKS.defaultBlockState();
	public static final BlockState SPRUCE_LOG = Blocks.SPRUCE_LOG.defaultBlockState();
	public static final BlockState SPRUCE_STRIPPED_LOG = Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState();
	public static final BlockState SPRUCE_SLAB = Blocks.SPRUCE_SLAB.defaultBlockState();

	// --- utility blocks ------------------------------------------------------------------------
	public static final BlockState CRAFTING_TABLE = Blocks.CRAFTING_TABLE.defaultBlockState();
	public static final BlockState FURNACE = Blocks.FURNACE.defaultBlockState();
	public static final BlockState BARREL = Blocks.BARREL.defaultBlockState();
	public static final BlockState CAMPFIRE = Blocks.CAMPFIRE.defaultBlockState()
		.setValue(net.minecraft.world.level.block.CampfireBlock.LIT, true);

	// --- ores ----------------------------------------------------------------------------------
	public static final BlockState COAL_ORE = Blocks.COAL_ORE.defaultBlockState();
	public static final BlockState IRON_ORE = Blocks.IRON_ORE.defaultBlockState();
	public static final BlockState COPPER_ORE = Blocks.COPPER_ORE.defaultBlockState();
	public static final BlockState REDSTONE_ORE = Blocks.REDSTONE_ORE.defaultBlockState();
	public static final BlockState DEEPSLATE_COAL_ORE = Blocks.DEEPSLATE_COAL_ORE.defaultBlockState();
	public static final BlockState DEEPSLATE_IRON_ORE = Blocks.DEEPSLATE_IRON_ORE.defaultBlockState();
	public static final BlockState DEEPSLATE_COPPER_ORE = Blocks.DEEPSLATE_COPPER_ORE.defaultBlockState();
	public static final BlockState DEEPSLATE_REDSTONE_ORE = Blocks.DEEPSLATE_REDSTONE_ORE.defaultBlockState();
	public static final BlockState DEEPSLATE_GOLD_ORE = Blocks.DEEPSLATE_GOLD_ORE.defaultBlockState();
	public static final BlockState GOLD_ORE = Blocks.GOLD_ORE.defaultBlockState();

	/** Concrete / masonry wall blocks used for the shells of ruined buildings. */
	public static final BlockState[] WALLS = {
		CONCRETE_LIGHT, CONCRETE_GRAY, STONE_BRICK, STONE_BRICK_CRACKED, SMOOTH_STONE, POLISHED_ANDESITE, TUFF_BRICK, DEEPSLATE_TILE
	};

	/** Darker blocks used for foundations, kerbs and the lower floors of megastructures. */
	public static final BlockState[] HEADERS = {
		CONCRETE_GRAY, STONE_BRICK_CHISELED, DEEPSLATE_BRICK, SMOOTH_STONE
	};

	/** Blocks used for floors, walkways and rooftops. */
	public static final BlockState[] FLOORS = {
		SMOOTH_STONE, CONCRETE_GRAY, POLISHED_ANDESITE, STONE_BRICK, DEEPSLATE_TILE
	};

	/** Blocks used for the pavement of abandoned streets. */
	public static final BlockState[] PAVEMENT = {
		CONCRETE_GRAY, CONCRETE_LIGHT, ANDESITE, SMOOTH_STONE, CONCRETE_GRAY_POWDER
	};

	public static BlockState wall(long hash) {
		return WALLS[(int) Math.floorMod(hash, WALLS.length)];
	}

	public static BlockState header(long hash) {
		return HEADERS[(int) Math.floorMod(hash, HEADERS.length)];
	}

	public static BlockState floor(long hash) {
		return FLOORS[(int) Math.floorMod(hash, FLOORS.length)];
	}

	public static BlockState pavement(long hash) {
		return PAVEMENT[(int) Math.floorMod(hash, PAVEMENT.length)];
	}

	/** Window material for the given position hash; returns air for a blown out window. */
	public static BlockState window(long hash) {
		int variant = (int) Math.floorMod(hash, 12L);

		if (variant < 3) {
			return GLASS_PANE;
		} else if (variant < 5) {
			return GLASS_PANE_GRAY;
		} else if (variant < 6) {
			return TINTED_GLASS;
		} else if (variant < 7) {
			return IRON_BARS;
		}

		return Blocks.AIR.defaultBlockState();
	}

	/** Bed halves are two blocks; this builds a valid bed state for the given half. */
	public static BlockState bed(Direction facing, BedPart part) {
		return Blocks.RED_BED.defaultBlockState()
			.setValue(BedBlock.FACING, facing)
			.setValue(BedBlock.PART, part);
	}
}
