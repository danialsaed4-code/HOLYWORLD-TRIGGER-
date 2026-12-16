package dev.legitcrit.hw;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Random;

public final class BehaviorTracker {
    private static final Random RNG = new Random();

    private static final Deque<Long> recentIntervals = new ArrayDeque<>();
    private static final int WINDOW = 40;

    private static final Deque<Long> recentLeads = new ArrayDeque<>();
    private static final Deque<Double> recentOffsets = new ArrayDeque<>();

    private static long lastHitAt = 0L;

    public static void recordHit(long now) {
        if (lastHitAt != 0L) {
            recentIntervals.addLast(now - lastHitAt);
            if (recentIntervals.size() > WINDOW) recentIntervals.removeFirst();
        }
        lastHitAt = now;
    }

    public static void recordLead(long lead) {
        recentLeads.addLast(lead);
        if (recentLeads.size() > WINDOW) recentLeads.removeFirst();
    }

    public static void recordOffset(double off) {
        recentOffsets.addLast(off);
        if (recentOffsets.size() > WINDOW) recentOffsets.removeFirst();
    }

    public static double meanInterval() {
        if (recentIntervals.isEmpty()) return Config.get().clickBaseMs;
        long sum = 0;
        for (long v : recentIntervals) sum += v;
        return (double) sum / recentIntervals.size();
    }

    public static double stdInterval() {
        if (recentIntervals.size() < 2) return Config.get().clickJitterMs;
        double mean = meanInterval();
        double sum = 0;
        for (long v : recentIntervals) sum += (v - mean) * (v - mean);
        return Math.sqrt(sum / recentIntervals.size());
    }

    public static long nextInterval() {
        Config c = Config.get();
        double std = stdInterval();
        double jitter = Math.max(c.clickJitterMs, std * 1.2);
        double g = RNG.nextGaussian();
        long v = (long) (c.clickBaseMs + g * jitter);
        return clamp(v, c.clickMinMs, c.clickMaxMs);
    }

    public static long nextLead() {
        Config c = Config.get();
        long lead = c.jumpLeadMinMs + (long) (RNG.nextDouble() * (c.jumpLeadMaxMs - c.jumpLeadMinMs));
        if (recentLeads.size() >= 3) {
            Long[] arr = recentLeads.toArray(new Long[0]);
            long a = arr[arr.length - 1];
            long b = arr[arr.length - 2];
            long d = arr[arr.length - 3];
            if (Math.abs(a - b) < 5 && Math.abs(b - d) < 5) {
                lead = clamp(lead + (RNG.nextBoolean() ? 12 : -12), c.jumpLeadMinMs, c.jumpLeadMaxMs);
            }
        }
        recordLead(lead);
        return lead;
    }

    private static long clamp(long v, long lo, long hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
