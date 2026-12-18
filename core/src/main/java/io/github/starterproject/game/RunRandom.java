package io.github.starterproject.game;

import java.util.Random;

/**
 * Deterministic randomness for a run. A run has one seed; every gameplay system draws from its own
 * named stream derived from that seed (e.g. "level" on floor 1, "battle" at floor 1 / node 3), so
 * the same seed always yields the same map, shuffles and rewards, regardless of how other systems
 * consume random numbers. Streams are stateless, so nothing but the seed needs to be saved.
 */
public class RunRandom {
    private final long seed;

    public RunRandom(long seed) {
        this.seed = seed & Long.MAX_VALUE;
    }

    public static RunRandom fresh() {
        return new RunRandom(new Random().nextLong());
    }

    /** Parses a seed code produced by {@link #code()}. */
    public static RunRandom fromCode(String code) {
        return new RunRandom(Long.parseLong(code.trim().toLowerCase(), 36));
    }

    /** Short, human-readable seed, e.g. "3K9F2X7QZ1A". */
    public String code() {
        return Long.toString(seed, 36).toUpperCase();
    }

    public Random stream(String name, long... salts) {
        long h = mix(seed ^ mix(stableHash(name)));
        for (long salt : salts) {
            h = mix(h + 0x9E3779B97F4A7C15L * (salt + 1));
        }
        return new Random(h);
    }

    private static long stableHash(String s) {
        long h = 1125899906842597L;
        for (int i = 0; i < s.length(); i++) {
            h = 31 * h + s.charAt(i);
        }
        return h;
    }

    /** SplitMix64 finalizer. */
    private static long mix(long z) {
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }
}
