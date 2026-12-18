package io.github.starterproject.map;

public class Enemy extends MapNode {
    public EnemyEntity entity;

    public enum EnemyEntity {
        RAT,
        SLIME,
    }

    public Enemy() {
        this(new java.util.Random());
    }

    public Enemy(java.util.Random random) {
        this.entity = randomEnum(EnemyEntity.class, random);
    }

    @Override
    public Runnable getOnClick() {
        return null;
    }

    @Override
    public String getMapTexture() {
        return "nodes/enemy.png";
    }

    @Override
    public String getName() {
        return entity.name();
    }

    @Override
    public MapNodeType getNodeType() {
        return MapNodeType.ENEMY;
    }

    @Override
    public int getWeight() {
        return 3;
    }
}
