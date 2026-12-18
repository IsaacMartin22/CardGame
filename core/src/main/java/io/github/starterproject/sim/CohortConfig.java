package io.github.starterproject.sim;

/** How one group ("cohort") of simulated runs chooses cards at the post-battle card reward. */
public class CohortConfig {
    public enum Pick {
        /** Uniformly random among the offered cards (never skips). */
        RANDOM,
        /** Always skip the card reward. */
        SKIP,
        /** Always take {@link #forcedCard} when offered, otherwise skip. */
        FORCED
    }

    public final String label;
    public final Pick pick;
    public final String forcedCard;

    public CohortConfig(String label, Pick pick, String forcedCard) {
        this.label = label;
        this.pick = pick;
        this.forcedCard = forcedCard;
    }
}
