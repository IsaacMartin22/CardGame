package io.github.starterproject.sim;

import io.github.starterproject.game.CardRewards;

/** Everything aggregated for one cohort of simulated runs. */
public class CohortStats {
    public static final int STRATA = 32;
    public static final int METRIC_HP_LOST = 0;
    public static final int METRIC_TURNS = 1;
    public static final int METRIC_LOSS = 2;
    public static final int METRIC_FINAL_HP = 0;
    public static final int METRIC_COMPLETED = 1;

    public final CohortConfig config;
    public int runs;
    public int completed;
    public final Acc finalHp = new Acc();
    public final Acc battlesWon = new Acc();
    public final Acc turns = new Acc();

    private final int cards = CardRewards.POOL_NAMES.size();
    /** [stratum = fight number in the run][card][has picked copies ? 1 : 0][metric] */
    private final Acc[][][][] battle = newAcc(STRATA, cards, 2, 3);
    /** [stratum = reward number in the run][card][picked ? 1 : 0][metric], only for rewards where the card was offered. */
    private final Acc[][][][] reward = newAcc(STRATA, cards, 2, 2);
    public final int[] offered = new int[cards];
    public final int[] picked = new int[cards];

    public CohortStats(CohortConfig config) {
        this.config = config;
    }

    private static Acc[][][][] newAcc(int a, int b, int c, int d) {
        Acc[][][][] arr = new Acc[a][b][c][d];
        for (Acc[][][] x : arr) for (Acc[][] y : x) for (Acc[] z : y) for (int i = 0; i < z.length; i++) z[i] = new Acc();
        return arr;
    }

    public void add(RunSimulator.Result result) {
        runs++;
        if (result.completed) completed++;
        finalHp.add(result.finalHp);
        battlesWon.add(result.battlesWon);
        turns.add(result.turns);

        for (RunSimulator.BattleResult b : result.battles) {
            int s = Math.min(STRATA - 1, b.ordinal);
            for (int c = 0; c < cards; c++) {
                int has = b.pickedCopies[c] > 0 ? 1 : 0;
                battle[s][c][has][METRIC_HP_LOST].add(b.hpLost);
                battle[s][c][has][METRIC_TURNS].add(b.turns);
                battle[s][c][has][METRIC_LOSS].add(b.won ? 0 : 1);
            }
        }
        for (RunSimulator.RewardResult r : result.rewards) {
            int s = Math.min(STRATA - 1, r.ordinal);
            for (String name : r.offered) {
                int c = CardRewards.POOL_NAMES.indexOf(name);
                if (c < 0) continue;
                boolean wasPicked = name.equals(r.picked);
                offered[c]++;
                if (wasPicked) picked[c]++;
                int slot = wasPicked ? 1 : 0;
                reward[s][c][slot][METRIC_FINAL_HP].add(result.finalHp);
                reward[s][c][slot][METRIC_COMPLETED].add(result.completed ? 1 : 0);
            }
        }
    }

    /** Battles with the card (picked at least once) minus battles without, matched by battle number. */
    public Effect battleEffect(int card, int metric) {
        Acc[] with = new Acc[STRATA];
        Acc[] without = new Acc[STRATA];
        for (int s = 0; s < STRATA; s++) {
            with[s] = battle[s][card][1][metric];
            without[s] = battle[s][card][0][metric];
        }
        return Effect.stratified(with, without);
    }

    public long battlesWith(int card) {
        long n = 0;
        for (int s = 0; s < STRATA; s++) n += battle[s][card][1][METRIC_HP_LOST].n;
        return n;
    }

    /** Among rewards that offered the card: runs that picked it minus runs that took a different card, matched by reward number. */
    public Effect pickEffect(int card, int metric) {
        Acc[] with = new Acc[STRATA];
        Acc[] without = new Acc[STRATA];
        for (int s = 0; s < STRATA; s++) {
            with[s] = reward[s][card][1][metric];
            without[s] = reward[s][card][0][metric];
        }
        return Effect.stratified(with, without);
    }
}
