package dev.hollowfrost.world.layout;

/** Position based hashing helpers used by the structure generators. */
public final class PosHash {
	private PosHash() {
	}

	public static long hash(long seed, int a, int b, int salt) {
		long h = NoiseField.splitMix(seed ^ 0x5DEECE66DL);
		h = NoiseField.splitMix(h + a * 0x9E3779B97F4A7C15L);
		h = NoiseField.splitMix(h + b * 0xC2B2AE3D27D4EB4FL);
		return NoiseField.splitMix(h + salt * 0x165667B19E3779F9L);
	}

	public static long hash(long seed, int a, int b, int c, int salt) {
		long h = hash(seed, a, b, salt);
		return NoiseField.splitMix(h + c * 0xD6E8FEB86659FD93L);
	}

	/** Uniform value in [0, 1). */
	public static double unit(long seed, int a, int b, int c, int salt) {
		return (hash(seed, a, b, c, salt) >>> 11) * 0x1.0p-53;
	}}
