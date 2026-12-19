package dev.hollowfrost.world.gen;

import java.util.function.IntFunction;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * Writes block states into a single chunk. Every write is clipped to the chunk so that structure
 * generators can be written as if they own the whole world while never touching a neighbour chunk.
 */
public final class ChunkWriter {
	private final ChunkAccess chunk;
	private final int minX;
	private final int minZ;
	private final int maxX;
	private final int maxZ;
	private final int minY;
	private final int maxY;
	private final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

	private BuildingSupplies building;
    void beginBuilding(int y,int height) {
        building=new BuildingSupplies(this,y,height);
    }
    void finishBuilding(dev.hollowfrost.world.layout.WorldLayout.Lot lot) {
        var captured=building;
        building=null;
        captured.scatter(lot);
    }

    public ChunkWriter(ChunkAccess chunk) {
		this.chunk = chunk;
		ChunkPos pos = chunk.getPos();
		this.minX = pos.getMinBlockX();
		this.minZ = pos.getMinBlockZ();
		this.maxX = this.minX + 15;
		this.maxZ = this.minZ + 15;
		this.minY = chunk.getMinBuildHeight();
		this.maxY = chunk.getMaxBuildHeight() - 1;
	}

	public ChunkAccess chunk() {
		return this.chunk;
	}

	public boolean contains(int x, int z) {
		return x >= this.minX && x <= this.maxX && z >= this.minZ && z <= this.maxZ;
	}

	public boolean intersects(int x0, int z0, int x1, int z1) {
		return x1 >= this.minX && x0 <= this.maxX && z1 >= this.minZ && z0 <= this.maxZ;
	}

	public BlockState get(int x, int y, int z) {
		if (!this.contains(x, z) || y < this.minY || y > this.maxY) {
			return Blocks.AIR.defaultBlockState();
		}

		this.cursor.set(x, y, z);
		return this.chunk.getBlockState(this.cursor);
	}

    // While filling one roofed column at NOISE time, all four height maps
    // are already bounded below by its solid roof. Keep entity changes on
    // the normal path. No column state is shared with a neighbouring chunk.
    private int roofY=Integer.MIN_VALUE,roofX,roofZ;
    void sealColumn(int x,int y,int z,BlockState roof){
        set(x,y,z,roof);
        if(y<=maxY&&chunk instanceof net.minecraft.world.level.chunk.ProtoChunk){
            roofX=x;roofY=y;roofZ=z;
        }
    }
    void endColumn(){roofY=Integer.MIN_VALUE;}

    /** Places a block, keeping the vanilla heightmaps up to date. */
	public void set(int x, int y, int z, BlockState state) {
		if (x < this.minX || x > this.maxX || z < this.minZ || z > this.maxZ || y < this.minY || y > this.maxY) {
			return;
		}

        if(y<roofY&&x==roofX&&z==roofZ&&!state.hasBlockEntity()){
            LevelChunkSection section=chunk.getSection(chunk.getSectionIndex(y));
            BlockState before=section.getBlockState(x&15,y&15,z&15);
            if(before==state)return;
            if(!before.hasBlockEntity()){
                section.setBlockState(x&15,y&15,z&15,state,false);
                return;
            }
        }
        this.cursor.set(x, y, z);

        BlockState old = chunk.getBlockState(cursor);
        if (building != null) building.record(x,y,z,state);
        if (old == state) {
			return;
		}

		boolean oldEntity = old.hasBlockEntity();
        this.chunk.setBlockState(this.cursor, state, false);
        if (state.hasBlockEntity() && state.getBlock() instanceof net.minecraft.world.level.block.EntityBlock factory) {
            var entity = factory.newBlockEntity(cursor.immutable(), state);
            if (entity != null) chunk.setBlockEntity(entity);
        } else if (oldEntity) {
            chunk.removeBlockEntity(cursor);
        }
	}

	/**
	 * Fills a vertical run of blocks straight into the chunk sections, hoisting the section lookup so
	 * the bulk stone body of a chunk costs one palette write per block. Heightmaps cannot be affected
	 * because the run stays strictly below the already written surface.
	 */
	public void deepColumn(int x, int z, int fromY, int toY, IntFunction<BlockState> stateFor) {
		if (x < this.minX || x > this.maxX || z < this.minZ || z > this.maxZ) {
			return;
		}

		int y0 = Math.max(this.minY, Math.min(fromY, toY));
		int y1 = Math.min(this.maxY, Math.max(fromY, toY));
		int sectionIndex = Integer.MIN_VALUE;
		LevelChunkSection section = null;
		int localX = x & 15;
		int localZ = z & 15;

		for (int y = y1; y >= y0; y--) {
			int index = this.chunk.getSectionIndex(y);

			if (index != sectionIndex) {
				sectionIndex = index;
				section = this.chunk.getSection(index);
			}

			section.setBlockState(localX, y & 15, localZ, stateFor.apply(y), false);
		}
	}

	public void setAir(int x, int y, int z) {
		this.set(x, y, z, Blocks.AIR.defaultBlockState());
	}

	public void fill(int x0, int y0, int z0, int x1, int y1, int z1, BlockState state) {
		int minBoxX = Math.min(x0, x1);
		int maxBoxX = Math.max(x0, x1);
		int minBoxY = Math.min(y0, y1);
		int maxBoxY = Math.max(y0, y1);
		int minBoxZ = Math.min(z0, z1);
		int maxBoxZ = Math.max(z0, z1);

		if (!this.intersects(minBoxX, minBoxZ, maxBoxX, maxBoxZ)) {
			return;
		}

		int fromX = Math.max(minBoxX, this.minX);
		int toX = Math.min(maxBoxX, this.maxX);
		int fromZ = Math.max(minBoxZ, this.minZ);
		int toZ = Math.min(maxBoxZ, this.maxZ);
		int fromY = Math.max(minBoxY, this.minY);
		int toY = Math.min(maxBoxY, this.maxY);

        // Facades and partitions are vertical runs. Within this one sealed
        // column use the section palette directly, keeping entities on set().
        if(x0==x1 && z0==z1 && x0==roofX && z0==roofZ && toY<roofY && !state.hasBlockEntity()){
            int lx=x0&15,lz=z0&15;
            for(int y=fromY;y<=toY;){
                var section=chunk.getSection(chunk.getSectionIndex(y));
                int stop=Math.min(toY,y|15);
                while(y<=stop){
                    var prior=section.getBlockState(lx,y&15,lz);
                    if(prior.hasBlockEntity())set(x0,y,z0,state);
                    else if(prior!=state)section.setBlockState(lx,y&15,lz,state,false);
                    y++;
                }
            }
            return;
        }
		for (int y = fromY; y <= toY; y++) {
            if(state.isAir() && building==null && chunk.getSection(chunk.getSectionIndex(y)).hasOnlyAir()){
                y|=15;
                continue;
            }
			for (int z = fromZ; z <= toZ; z++) {
				for (int x = fromX; x <= toX; x++) {
					this.set(x, y, z, state);
				}
			}
		}
	}

	public void fillAir(int x0, int y0, int z0, int x1, int y1, int z1) {
		this.fill(x0, y0, z0, x1, y1, z1, Blocks.AIR.defaultBlockState());
	}

	/** Hollow box: floor, ceiling and four walls, interior left untouched. */
	public void walls(int x0, int y0, int z0, int x1, int y1, int z1, BlockState state) {
		int minBoxX = Math.min(x0, x1);
		int maxBoxX = Math.max(x0, x1);
		int minBoxZ = Math.min(z0, z1);
		int maxBoxZ = Math.max(z0, z1);

		if (!this.intersects(minBoxX, minBoxZ, maxBoxX, maxBoxZ)) {
			return;
		}

		for (int y = y0; y <= y1; y++) {
			for (int z = minBoxZ; z <= maxBoxZ; z++) {
				for (int x = minBoxX; x <= maxBoxX; x++) {
					boolean edge = x == minBoxX || x == maxBoxX || z == minBoxZ || z == maxBoxZ || y == y0 || y == y1;

					if (edge) {
						this.set(x, y, z, state);
					}
				}
			}
		}
	}

	public void chest(int x, int y, int z, Direction facing, ResourceKey<LootTable> table, long lootSeed) {
		BlockState state = Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, facing);
		this.set(x, y, z, state);

		if (!this.contains(x, z)) {
			return;
		}

        if(chunk.getBlockEntity(cursor.set(x,y,z)) instanceof ChestBlockEntity chest)
            chest.setLootTable(table, lootSeed == 0 ? 1 : lootSeed);
	}

	public void snowLayer(int x, int y, int z, int layers) {
		int clamped = Math.max(1, Math.min(8, layers));
		this.set(x, y, z, Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, clamped));
	}

	/** Marks a fluid so vanilla re-evaluates it once the chunk becomes a full chunk. */
	public void markFluid(int x, int y, int z) {
		if (this.contains(x, z) && y >= this.minY && y <= this.maxY) {
			this.chunk.markPosForPostprocessing(new BlockPos(x, y, z));
		}
	}

	public void rubble(int x, int y, int z, long hash) {
		int variant = (int) Math.floorMod(hash, 7L);

		switch (variant) {
			case 0 -> this.set(x, y, z, Blocks.COBBLESTONE.defaultBlockState());
			case 1 -> this.set(x, y, z, Blocks.GRAVEL.defaultBlockState());
			case 2 -> this.set(x, y, z, Blocks.ANDESITE.defaultBlockState());
			case 3 -> this.set(x, y, z, Blocks.STONE_BRICKS.defaultBlockState());
			case 4 -> this.set(x, y, z, Blocks.CRACKED_STONE_BRICKS.defaultBlockState());
			case 5 -> this.set(x, y, z, Blocks.COBWEB.defaultBlockState());
			default -> this.snowLayer(x, y, z, 1 + (int) Math.floorMod(hash >> 8, 3L));
		}
	}

	static {
		// Resolve the loot table registry early so a broken registry fails loudly during generation.
		assert Registries.LOOT_TABLE != null;
	}
}
