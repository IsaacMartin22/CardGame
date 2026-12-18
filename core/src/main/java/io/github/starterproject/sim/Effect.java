package io.github.starterproject.sim;

/** A difference in means (with minus without) and how sure we are about it. */
public class Effect {
    public final double diff;
    public final double stdErr;
    public final long nWith;
    public final long nWithout;
    public final boolean valid;

    public Effect(double diff, double stdErr, long nWith, long nWithout, boolean valid) {
        this.diff = diff;
        this.stdErr = stdErr;
        this.nWith = nWith;
        this.nWithout = nWithout;
        this.valid = valid;
    }

    /** 95% confidence half-width. */
    public double ci95() {
        return 1.96 * stdErr;
    }

    public boolean significant() {
        return valid && Math.abs(diff) > ci95();
    }

    /**
     * Compares "with" against "without" within each stratum (e.g. the same battle number) and averages the
     * per-stratum differences, weighting each by how much data it has. Stratifying keeps a card that is only
     * ever picked late from looking different just because late battles are different.
     */
    public static Effect stratified(Acc[] with, Acc[] without) {
        double sumW = 0, sumWD = 0, sumW2Var = 0;
        long nWith = 0, nWithout = 0;
        for (int s = 0; s < with.length; s++) {
            Acc a = with[s];
            Acc b = without[s];
            if (a.n < 1 || b.n < 1) continue;
            double w = (double) a.n * b.n / (a.n + b.n);
            double d = a.mean() - b.mean();
            double var = a.variance() / a.n + b.variance() / b.n;
            sumW += w;
            sumWD += w * d;
            sumW2Var += w * w * var;
            nWith += a.n;
            nWithout += b.n;
        }
        if (sumW == 0) {
            return new Effect(0, 0, 0, 0, false);
        }
        return new Effect(sumWD / sumW, Math.sqrt(sumW2Var) / sumW, nWith, nWithout, true);
    }
}
