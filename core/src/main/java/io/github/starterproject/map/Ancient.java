package io.github.starterproject.map;

public class Ancient extends MapNode {
    public AncientEntity entity;
    public enum AncientEntity {
        WHALE
    }

    public Ancient() {
        this(new java.util.Random());
    }

    public Ancient(java.util.Random random) {
        this.entity = randomEnum(AncientEntity.class, random);
    }

    @Override
    public Runnable getOnClick() {
        return null;
    }

    @Override
    public String getMapTexture() {
        return "nodes/ancient.png";
    }

    @Override
    public String getName() {
        return entity.name();
    }

    @Override
    public MapNodeType getNodeType() {
        return MapNodeType.ANCIENT;
    }

    @Override
    public int getWeight() {
        return 0;
    }
}
