package io.github.starterproject.map;

public class Elite extends MapNode {
    public EliteEntity entity;

    public enum EliteEntity {
        RAT,
        SLIME,
    }

    public Elite() {
        this(new java.util.Random());
    }

    public Elite(java.util.Random random) {
        this.entity = randomEnum(EliteEntity.class, random);
    }

    @Override
    public Runnable getOnClick() {
        return null;
    }

    @Override
    public String getMapTexture() {
        return "nodes/elite.png";
    }

    @Override
    public String getName() {
        return entity.name();
    }

    @Override
    public MapNodeType getNodeType() {
        return MapNodeType.ELITE;
    }

    @Override
    public int getWeight() {
        return 1;
    }
}
