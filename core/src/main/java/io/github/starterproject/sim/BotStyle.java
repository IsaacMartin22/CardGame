package io.github.starterproject.sim;

/** How the simulated player plays its hand in battle. */
public enum BotStyle {
    /** Plays everything in a fixed priority order (draw, setup, debuffs, attacks, then block), then ends the turn. */
    GREEDY("Greedy (priority order)"),
    /** Plays a random card, or ends the turn, at random. A useful lower bound on play quality. */
    RANDOM("Random");

    public final String label;

    BotStyle(String label) {
        this.label = label;
    }
}
