package io.github.starterproject.sim;

/** Running count / mean / variance of a value. */
public class Acc {
    public long n;
    public double sum;
    public double sumSq;

    public void add(double x) {
        n++;
        sum += x;
        sumSq += x * x;
    }

    public double mean() {
        return n == 0 ? 0 : sum / n;
    }

    /** Sample variance of the values. */
    public double variance() {
        if (n < 2) return 0;
        double m = mean();
        return Math.max(0, (sumSq - n * m * m) / (n - 1));
    }

    /** Standard error of the mean. */
    public double stdErr() {
        return n < 2 ? 0 : Math.sqrt(variance() / n);
    }
}
