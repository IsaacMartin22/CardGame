package io.github.starterproject.cards;

/**
 * A card defined purely by numbers, named "E{cost} B{block} A{attack} V{velocity} D{draw}".
 * <ul>
 *   <li>E: energy cost.</li>
 *   <li>B: block. Positive gains block (divided by velocity, like Defend); negative loses that much block.</li>
 *   <li>A: attack. Deals A x velocity damage.</li>
 *   <li>V: velocity change (positive or negative).</li>
 *   <li>D: cards drawn.</li>
 * </ul>
 * A card whose block or velocity cost the player can't currently pay (block below 0, or velocity below 1) can't be played.
 */
public class StatCard extends Card {
    public final int cost;
    public final int block;
    public final int attack;
    public final int velocity;
    public final int draw;

    public StatCard(int cost, int block, int attack, int velocity, int draw) {
        this.cost = cost;
        this.block = block;
        this.attack = attack;
        this.velocity = velocity;
        this.draw = draw;
    }

    public static String nameFor(int cost, int block, int attack, int velocity, int draw) {
        return "E" + cost + " B" + signed(block) + " A" + attack + " V" + signed(velocity) + " D" + draw;
    }

    private static String signed(int value) {
        return value > 0 ? "+" + value : String.valueOf(value);
    }

    @Override
    public int getCost() {
        return cost;
    }

    @Override
    public CardType getType() {
        return attack > 0 ? CardType.ATTACK : CardType.SKILL;
    }

    @Override
    public String getName() {
        return nameFor(cost, block, attack, velocity, draw);
    }

    @Override
    public String getDescription() {
        StringBuilder text = new StringBuilder();
        if (attack > 0) text.append("Deal ").append(attack).append(" x Velocity damage. ");
        if (block > 0) text.append("Gain ").append(block).append(" Block (divided by Velocity). ");
        if (block < 0) text.append("Lose ").append(-block).append(" Block. ");
        if (velocity > 0) text.append("Velocity +").append(velocity).append(". ");
        if (velocity < 0) text.append("Velocity ").append(velocity).append(". ");
        if (draw > 0) text.append("Draw ").append(draw).append(". ");
        return text.length() == 0 ? "Does nothing." : text.toString().trim();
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
    public boolean isPlayable(int currentBlock, int currentVelocity) {
        return currentBlock + Math.min(0, block) >= 0 && currentVelocity + velocity >= 1;
    }

    @Override
    public String getArtworkPath() {
        if (attack > 0) return "cards/skewer.png";
        if (block > 0) return "cards/defend.png";
        if (draw > 0) return "cards/search.png";
        return null;
    }
}
