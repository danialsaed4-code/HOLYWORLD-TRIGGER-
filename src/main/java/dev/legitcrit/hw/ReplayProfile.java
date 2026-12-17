package dev.legitcrit.hw;

import java.util.Random;

public final class ReplayProfile {
    public String name = "";
    public long recordedAt = 0L;

    public long[] intervals = new long[0];
    public double[] dots = new double[0];
    public long[] reactions = new long[0];

    public double meanInterval = 140;
    public double stdInterval = 25;
    public double meanDot = 0.95;
    public double stdDot = 0.02;
    public double meanReaction = 200;
    public double stdReaction = 50;
    public int samples = 0;

    private static final Random RNG = new Random();

    public void recompute() {
        samples = intervals.length;
        if (intervals.length > 0) {
            long sum = 0;
            for (long v : intervals) sum += v;
            meanInterval = (double) sum / intervals.length;
            double var = 0;
            for (long v : intervals) var += (v - meanInterval) * (v - meanInterval);
            stdInterval = Math.sqrt(var / intervals.length);
        }
        if (dots.length > 0) {
            double sum = 0;
            for (double v : dots) sum += v;
            meanDot = sum / dots.length;
            double var = 0;
            for (double v : dots) var += (v - meanDot) * (v - meanDot);
            stdDot = Math.sqrt(var / dots.length);
        }
        if (reactions.length > 0) {
            long sum = 0;
            for (long v : reactions) sum += v;
            meanReaction = (double) sum / reactions.length;
            double var = 0;
            for (long v : reactions) var += (v - meanReaction) * (v - meanReaction);
            stdReaction = Math.sqrt(var / reactions.length);
        }
    }

    public long sampleInterval() {
        if (intervals.length == 0) return Config.get().attackIntervalMinMs;
        long base = intervals[RNG.nextInt(intervals.length)];
        long jitter = (long) (RNG.nextGaussian() * Math.max(1.0, stdInterval * 0.15));
        long v = base + jitter;
        long min = Math.max(60, Config.get().attackIntervalMinMs - 20);
        long max = Config.get().attackIntervalMaxMs + 20;
        return Math.max(min, Math.min(max, v));
    }

    public double sampleMinDot() {
        if (dots.length == 0) return Config.get().minDot;
        double base = dots[RNG.nextInt(dots.length)];
        double jitter = RNG.nextGaussian() * Math.max(0.002, stdDot * 0.1);
        double v = base + jitter;
        return Math.max(0.80, Math.min(0.995, v));
    }

    public long sampleReaction() {
        if (reactions.length == 0) return 150;
        long base = reactions[RNG.nextInt(reactions.length)];
        long jitter = (long) (RNG.nextGaussian() * Math.max(1.0, stdReaction * 0.15));
        long v = base + jitter;
        return Math.max(60, Math.min(600, v));
    }
}
