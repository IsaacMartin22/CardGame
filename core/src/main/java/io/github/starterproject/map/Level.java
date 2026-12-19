package io.github.starterproject.map;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** One act's map. Nodes are listed from the end of the path to the start: index 0 is the boss, the last index is played first. */
public class Level {
    public static final int MAX_ACTS = 3;

    private static final MapNodeType[][] LAYOUTS = {
        // Act 1
        {MapNodeType.BOSS, MapNodeType.CAMPFIRE, MapNodeType.MERCHANT, MapNodeType.ELITE, MapNodeType.TREASURE,
            MapNodeType.ENEMY, MapNodeType.ENEMY, MapNodeType.ENEMY, MapNodeType.ANCIENT},
        // Act 2
        {MapNodeType.BOSS, MapNodeType.CAMPFIRE, MapNodeType.ELITE, MapNodeType.CAMPFIRE, MapNodeType.ENEMY,
            MapNodeType.ENEMY, MapNodeType.TREASURE, MapNodeType.ELITE, MapNodeType.MERCHANT, MapNodeType.ENEMY,
            MapNodeType.ENEMY, MapNodeType.ENEMY},
        // Act 3
        {MapNodeType.BOSS, MapNodeType.CAMPFIRE, MapNodeType.ELITE, MapNodeType.MERCHANT, MapNodeType.ELITE,
            MapNodeType.TREASURE, MapNodeType.ENEMY, MapNodeType.ENEMY, MapNodeType.ELITE, MapNodeType.CAMPFIRE,
            MapNodeType.ENEMY, MapNodeType.ENEMY, MapNodeType.ENEMY, MapNodeType.ENEMY},
    };

    /** The current act, starting at 1. */
    public int number;
    public List<MapNode> nodes;
    /** Increases every time the map is regenerated, so screens can tell when they must rebuild. */
    public int generation;

    public Level(Random random) {
        this.number = 1;
        this.nodes = new ArrayList<>();
        generateNodes(random);
    }

    public void reset(Random random) {
        number = 1;
        generateNodes(random);
    }

    public void generateNodes(Random random) {
        nodes.clear();
        for (MapNodeType type : LAYOUTS[Math.min(number, MAX_ACTS) - 1]) {
            nodes.add(create(type, random));
        }
        generation++;
    }

    private static MapNode create(MapNodeType type, Random random) {
        switch (type) {
            case BOSS: return new Boss(random);
            case ELITE: return new Elite(random);
            case ENEMY: return new Enemy(random);
            case ANCIENT: return new Ancient(random);
            case CAMPFIRE: return new Campfire();
            case MERCHANT: return new Merchant();
            case TREASURE: return new Treasure();
            default: throw new IllegalArgumentException("No map node for " + type);
        }
    }

    /** Moves to the next act and generates its map. */
    public void increaseFloor(Random random) {
        number++;
        generateNodes(random);
    }
}
