package dev.hollowfrost.world.layout;

/**
 * Deterministic, seed dependent value noise. Everything here is a pure function of the seed and the
 * world coordinates, which is what allows every chunk to be generated independently and in parallel.
 */
public final class NoiseField {
	private final long seed;

	public NoiseField(long seed) {
		this.seed = seed;
	}

	public static long splitMix(long value) {
		long z = value + 0x9E3779B97F4A7C15L;
		z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
		z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
		return z ^ (z >>> 31);
	}

	/** Stable 64 bit hash of an integer lattice point plus a salt. */
	public long hash(int x, int z, int salt) {
		long h = splitMix(this.seed ^ 0x6A09E667F3BCC909L);
		h = splitMix(h + x * 0x9E3779B97F4A7C15L);
		h = splitMix(h + z * 0xC2B2AE3D27D4EB4FL);
		h = splitMix(h + salt * 0x165667B19E3779F9L);
		return h;
	}

	public long hash(int x, int y, int z, int salt) {
		long h = splitMix(this.seed ^ 0xBB67AE8584CAA73BL);
		h = splitMix(h + x * 0x9E3779B97F4A7C15L);
		h = splitMix(h + y * 0xC2B2AE3D27D4EB4FL);
		h = splitMix(h + z * 0x165667B19E3779F9L);
		h = splitMix(h + salt * 0xD6E8FEB86659FD93L);
		return h;
	}

	/** Uniform value in [0, 1) for the given lattice point. */
	public double hash01(int x, int z, int salt) {
		return (hash(x, z, salt) >>> 11) * 0x1.0p-53;
	}

	public double hash01(int x, int y, int z, int salt) {
		return (hash(x, y, z, salt) >>> 11) * 0x1.0p-53;
	}

	private static double fade(double t) {
		return t * t * t * (t * (t * 6.0 - 15.0) + 10.0);
	}

	private static double lerp(double a, double b, double t) {
		return a + (b - a) * t;
	}

	public double lattice(int x, int z, int salt) {
		return hash01(x, z, salt) * 2.0 - 1.0;
	}

	/** Smooth value noise in [-1, 1]. */
	public double value(double x, double z, int salt) {
		int xi = floor(x);
		int zi = floor(z);
		double fx = fade(x - xi);
		double fz = fade(z - zi);
		double v00 = lattice(xi, zi, salt);
		double v10 = lattice(xi + 1, zi, salt);
		double v01 = lattice(xi, zi + 1, salt);
		double v11 = lattice(xi + 1, zi + 1, salt);
		return lerp(lerp(v00, v10, fx), lerp(v01, v11, fx), fz);
	}

	/** Fractal brownian motion built from {@link #value(double, double, int)}. */
	public double fbm(double x, double z, int octaves, int salt) {
		double sum = 0.0;
		double amplitude = 1.0;
		double norm = 0.0;
		double frequency = 1.0;

		for (int i = 0; i < octaves; i++) {
			sum += amplitude * value(x * frequency, z * frequency, salt + i * 71);
			norm += amplitude;
			amplitude *= 0.5;
			frequency *= 2.0;
		}

		return sum / norm;
	}

	/** Maps noise in [-1, 1] to [0, 1]. */
	public double fbm01(double x, double z, int octaves, int salt) {
		return fbm(x, z, octaves, salt) * 0.5 + 0.5;
	}

	public static int floor(double value) {
		int i = (int) value;
		return value < i ? i - 1 : i;
	}

	public static double smoothstep(double edge0, double edge1, double value) {
		if (edge1 <= edge0) {
			return value < edge0 ? 0.0 : 1.0;
		}

		double t = (value - edge0) / (edge1 - edge0);
		t = t < 0.0 ? 0.0 : (t > 1.0 ? 1.0 : t);
		return t * t * (3.0 - 2.0 * t);
	}
}
