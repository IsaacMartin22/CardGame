package io.github.starterproject.cards;

/** Deliberately bad card: used to check that the balance simulator ranks harmful cards as bad. */
public class Dynamite extends Card {
    @Override
    public int getCost() {
        return 1;
    }

    @Override
    public CardType getType() {
        return CardType.SKILL;
    }

    @Override
    public String getName() {
        return "Dynamite";
    }

    @Override
    public String getDescription() {
        return "Take 10 damage.";
    }

    @Override
    public Rarity getRarity() {
        return Rarity.COMMON;
    }

    @Override
    public boolean isUpgraded() {
        return false;
    }

    @Override
    public String getArtworkPath() {
        return null;
    }
}
