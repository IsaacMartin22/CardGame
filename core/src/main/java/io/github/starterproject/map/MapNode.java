package io.github.starterproject.map;

import java.util.Random;

public abstract class MapNode {
    public boolean visited = false;
    public <E extends Enum<E>> E randomEnum(Class<E> enumClass, Random random) {
        E[] constants = enumClass.getEnumConstants();
        int index = random.nextInt(constants.length);
        return constants[index];
    }

    /** Text used in the run history, e.g. "ENEMY (RAT)" or "MERCHANT". */
    public String describe() {
        String type = getNodeType().name();
        String name = getName();
        return type.equalsIgnoreCase(name) ? type : type + " (" + name + ")";
    }

    public abstract Runnable getOnClick();
    public abstract String getMapTexture();
    public abstract String getName();
    public abstract MapNodeType getNodeType();
    public abstract int getWeight();
}
