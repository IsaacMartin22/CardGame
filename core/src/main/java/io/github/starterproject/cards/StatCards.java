package io.github.starterproject.cards;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The 50 generated number-defined cards. Each row is {cost, block, attack, velocity, draw}. */
public final class StatCards {
    private StatCards() {}

    private static final int[][] SPECS = {
        // attacks
        {1, 0, 6, 0, 0}, {2, 0, 12, 0, 0}, {3, 0, 20, 0, 0}, {0, 0, 3, 0, 0}, {1, 0, 8, 0, 0},
        {2, 0, 10, 0, 0}, {1, 0, 4, 0, 1}, {2, 0, 9, 0, 1}, {1, 0, 5, 1, 0}, {2, 0, 8, 1, 0},
        {1, -3, 12, 0, 0}, {2, -5, 18, 0, 0}, {1, 0, 10, -1, 0}, {0, -4, 8, 0, 0},
        // block
        {1, 4, 0, 0, 0}, {1, 8, 0, 0, 0}, {2, 12, 0, 0, 0}, {2, 16, 0, 0, 0}, {0, 3, 0, 0, 0},
        {1, 6, 0, 0, 1}, {1, 5, 0, -1, 0}, {2, 10, 0, -1, 0}, {1, 10, 0, 1, 0}, {0, 6, 0, 0, 0},
        {3, 20, 0, 0, 0},
        // draw
        {0, 0, 0, 0, 1}, {1, 0, 0, 0, 2}, {1, 0, 0, 0, 3}, {2, 0, 0, 0, 4}, {0, 0, 0, 0, 2},
        {1, 2, 0, 0, 2}, {1, 0, 3, 0, 2},
        // velocity
        {0, 0, 0, 1, 0}, {1, 0, 0, 1, 0}, {1, 0, 0, 2, 0}, {2, 0, 0, 3, 0}, {1, 0, 0, -1, 0},
        {0, 0, 0, -1, 0}, {1, 0, 0, 1, 1}, {1, 3, 0, 1, 0}, {1, 0, 4, 2, 0},
        // mixed and deliberately odd
        {3, 0, 6, 0, 0}, {2, 0, 0, 0, 0}, {1, -6, 0, 0, 0}, {2, 0, 0, -1, 0}, {3, 0, 0, 0, 3},
        {1, 3, 6, 0, 0}, {2, 6, 12, 0, 0}, {3, 10, 15, 1, 1}, {0, -2, 5, 0, 1},
    };

    private static final Map<String, int[]> BY_NAME = new LinkedHashMap<>();

    static {
        for (int[] s : SPECS) {
            BY_NAME.put(StatCard.nameFor(s[0], s[1], s[2], s[3], s[4]), s);
        }
    }

    /** Names of all generated cards, in definition order. */
    public static List<String> names() {
        return Collections.unmodifiableList(new ArrayList<>(BY_NAME.keySet()));
    }

    /** A new card with the given generated name, or null if there is none. */
    public static StatCard create(String name) {
        int[] s = BY_NAME.get(name);
        return s == null ? null : new StatCard(s[0], s[1], s[2], s[3], s[4]);
    }
}
