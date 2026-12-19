package io.github.starterproject.cards;

/**
 * A card defined purely by numbers, named "C{cost} E{evade} A{attack} V{velocity} D{draw}" plus optional
 * status suffixes ("W", "S", "R") when non-zero.
 * <ul>
 *   <li>C: energy cost.</li>
 *   <li>E: evade. Positive gains evade (reduced by Slippery); negative loses that much evade.</li>
 *   <li>A: attack. Deals A x velocity damage.</li>
 *   <li>V: velocity change (positive or negative).</li>
 *   <li>D: cards drawn.</li>
 *   <li>W: Wobble inflicted on yourself (less energy next turn).</li>
 *   <li>S: Slippery inflicted on yourself (less evade from cards).</li>
 *   <li>R: Rattle inflicted on yourself (damage whenever you play an attack).</li>
 * </ul>
 * A card whose evade or velocity cost the player can't currently pay (evade below 0, or velocity below 1) can't be played.
 */
public class StatCard extends Card {
    public final int cost;
    public final int evade;
    public final int attack;
    public final int velocity;
    public final int draw;
    public final int wobble;
    public final int slippery;
    public final int rattle;

    public StatCard(int cost, int evade, int attack, int velocity, int draw) {
        this(cost, evade, attack, velocity, draw, 0, 0, 0);
    }

    public StatCard(int cost, int evade, int attack, int velocity, int draw, int wobble, int slippery, int rattle) {
        this.cost = cost;
        this.evade = evade;
        this.attack = attack;
        this.velocity = velocity;
        this.draw = draw;
        this.wobble = wobble;
        this.slippery = slippery;
        this.rattle = rattle;
    }

    public static String nameFor(int cost, int evade, int attack, int velocity, int draw) {
        return nameFor(cost, evade, attack, velocity, draw, 0, 0, 0);
    }

    public static String nameFor(int cost, int evade, int attack, int velocity, int draw, int wobble, int slippery, int rattle) {
        String name = "C" + cost + " E" + signed(evade) + " A" + attack + " V" + signed(velocity) + " D" + draw;
        if (wobble != 0) name += " W" + wobble;
        if (slippery != 0) name += " S" + slippery;
        if (rattle != 0) name += " R" + rattle;
        return name;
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
        return nameFor(cost, evade, attack, velocity, draw, wobble, slippery, rattle);
    }

    @Override
    public String getDescription() {
        StringBuilder text = new StringBuilder();
        if (attack > 0) text.append("Deal ").append(attack).append(" x Velocity damage. ");
        if (evade > 0) text.append("Gain ").append(evade).append(" Evade. ");
        if (evade < 0) text.append("Lose ").append(-evade).append(" Evade. ");
        if (velocity > 0) text.append("Velocity +").append(velocity).append(". ");
        if (velocity < 0) text.append("Velocity ").append(velocity).append(". ");
        if (draw > 0) text.append("Draw ").append(draw).append(". ");
        if (wobble > 0) text.append("Gain ").append(wobble).append(" Wobble. ");
        if (slippery > 0) text.append("Gain ").append(slippery).append(" Slippery. ");
        if (rattle > 0) text.append("Gain ").append(rattle).append(" Rattle. ");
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
    public boolean isPlayable(int currentEvade, int currentVelocity) {
        return currentEvade + Math.min(0, evade) >= 0 && currentVelocity + velocity >= 1;
    }

    @Override
    public String getArtworkPath() {
        if (attack > 0) return "cards/skewer.png";
        if (evade > 0) return "cards/defend.png";
        if (draw > 0) return "cards/search.png";
        return null;
    }
}
