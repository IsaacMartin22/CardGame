package io.github.starterproject.sim;

import io.github.starterproject.game.CardRewards;
import io.github.starterproject.game.RunRandom;

import java.util.ArrayList;
import java.util.List;

/**
 * A batch of simulated runs that is advanced a little each frame so the UI stays responsive.
 * Run number i uses the same seed in every cohort, so cohorts face identical maps, shuffles and card offers
 * and differ only by how they pick cards.
 */
public class SimulationJob {
    /** Light per-run record kept so runs can be found again and replayed from their seed. */
    public static class RunSummary {
        public final long seed;
        public final boolean completed;
        public final int finalHp;
        public final long pickedMask;

        RunSummary(long seed, boolean completed, int finalHp, long pickedMask) {
            this.seed = seed;
            this.completed = completed;
            this.finalHp = finalHp;
            this.pickedMask = pickedMask;
        }
    }

    public final List<CohortConfig> cohorts;
    public final List<CohortStats> stats = new ArrayList<>();
    public final List<List<RunSummary>> summaries = new ArrayList<>();
    public final BotStyle bot;
    public final int runsPerCohort;
    public final long baseSeed;

    private int nextRun;
    private int nextCohort;
    private boolean cancelled;

    public SimulationJob(List<CohortConfig> cohorts, BotStyle bot, int runsPerCohort, long baseSeed) {
        this.cohorts = cohorts;
        this.bot = bot;
        this.runsPerCohort = runsPerCohort;
        this.baseSeed = baseSeed;
        for (CohortConfig cohort : cohorts) {
            stats.add(new CohortStats(cohort));
            summaries.add(new ArrayList<RunSummary>());
        }
    }

    public long seedForRun(int run) {
        return new RunRandom(baseSeed).stream("simrun", run).nextLong() & Long.MAX_VALUE;
    }

    public long totalRuns() {
        return (long) runsPerCohort * cohorts.size();
    }

    public long completedRuns() {
        return (long) nextRun * cohorts.size() + nextCohort;
    }

    public boolean isDone() {
        return cancelled || nextRun >= runsPerCohort;
    }

    public boolean isCancelled() {
        return cancelled;
    }

    public void cancel() {
        cancelled = true;
    }

    /** Simulates runs until the time budget is used up. */
    public void step(long budgetMillis) {
        long deadline = System.nanoTime() + budgetMillis * 1_000_000L;
        while (!isDone() && System.nanoTime() < deadline) {
            long seed = seedForRun(nextRun);
            CohortConfig cohort = cohorts.get(nextCohort);
            RunSimulator.Result result = RunSimulator.simulate(seed, cohort, bot, false);
            stats.get(nextCohort).add(result);
            summaries.get(nextCohort).add(new RunSummary(seed, result.completed, result.finalHp, result.pickedMask));
            nextCohort++;
            if (nextCohort >= cohorts.size()) {
                nextCohort = 0;
                nextRun++;
            }
        }
    }

    /** Re-plays the given runs with full history logging. */
    public List<io.github.starterproject.game.RunRecord> replay(int cohort, List<RunSummary> runs) {
        List<io.github.starterproject.game.RunRecord> records = new ArrayList<>();
        for (RunSummary run : runs) {
            records.add(RunSimulator.simulate(run.seed, cohorts.get(cohort), bot, true).record);
        }
        return records;
    }

    public static long maskFor(String card) {
        int index = CardRewards.POOL_NAMES.indexOf(card);
        return index < 0 ? 0 : 1L << index;
    }
}
