package dev.hollowfrost.world.gen;

import dev.hollowfrost.world.layout.WorldLayout;
import dev.hollowfrost.world.layout.WorldLayout.District;
import dev.hollowfrost.world.layout.WorldLayout.TerrainSample;

/**
 * Per chunk scratch space: the writer plus a cache of the terrain samples so the layout noise is
 * evaluated once per column and shared by all the structure generators.
 */
public final class ChunkContext {
	private final ChunkWriter writer;
    private final District district;
    private final WorldLayout.Basin basin;
    public WorldLayout.Basin basin(){return basin;}
	private final WorldLayout layout;
	private final int chunkX;
	private final int chunkZ;
	private final int minX;
	private final int minZ;
	private final TerrainSample[] samples = new TerrainSample[256];
    // Each aligned 4x4 panel is reused across four adjacent rows and layers of concrete.
    private final long[][] panelKeys=new long[4][16];
    private int panelLayer=-1,panelRow;
    long[] panels(int layer,int x,int z){
        if(panelLayer!=layer || panelRow!=(z>>2)){
            panelLayer=layer;panelRow=z>>2;
            for(int i=0;i<4;i++)for(int j=0;j<16;j++)
                panelKeys[i][j]=layout.noise().hash((minX>>2)+i,j,panelRow,821+layer);
        }
        return panelKeys[(x&15)>>2];
    }

	public ChunkContext(ChunkWriter writer, WorldLayout layout, int chunkX, int chunkZ) {
		this.writer = writer;
		this.layout = layout;
		this.chunkX = chunkX;
		this.chunkZ = chunkZ;
		this.minX = chunkX * 16;
		this.minZ = chunkZ * 16;
        district=layout.local(minX,minZ);
        basin=layout.basin(chunkX>>4,chunkZ>>4);
	}

	public ChunkWriter writer() {
		return this.writer;
	}

	public WorldLayout layout() {
		return this.layout;
	}

	public int chunkX() {
		return this.chunkX;
	}

	public int chunkZ() {
		return this.chunkZ;
	}

	public int minX() {
		return this.minX;
	}

	public int minZ() {
		return this.minZ;
	}

	public int maxX() {
		return this.minX + 15;
	}

	public int maxZ() {
		return this.minZ + 15;
	}

	public TerrainSample sample(int x, int z) {
		if (x >= this.minX && x <= this.maxX() && z >= this.minZ && z <= this.maxZ()) {
			int index = (z - this.minZ) * 16 + (x - this.minX);
			TerrainSample sample = this.samples[index];

			if (sample == null) {
				sample = this.layout.sample(x,z,district,basin);
				this.samples[index] = sample;
			}

			return sample;
		}

		return this.layout.sample(x, z);
	}

	public District district() { return layout.districtAt(minX + 8, minZ + 8); }
}
