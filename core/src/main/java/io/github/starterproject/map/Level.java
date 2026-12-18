package io.github.starterproject.map;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class Level {
    public int number;
    public List<MapNode> nodes;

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
        nodes.add(new Boss(random));
        nodes.add(new Campfire());
        nodes.add(new Merchant());
        nodes.add(new Elite(random));
        nodes.add(new Treasure());
        nodes.add(new Enemy(random));
        nodes.add(new Enemy(random));
        nodes.add(new Enemy(random));
        nodes.add(new Ancient(random));
    }

    public void increaseFloor(Random random) {
        number++;
        generateNodes(random);
    }
}
