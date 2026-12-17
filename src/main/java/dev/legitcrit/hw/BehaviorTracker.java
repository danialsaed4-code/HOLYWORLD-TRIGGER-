package dev.legitcrit.hw;

import java.util.ArrayDeque;
import java.util.Deque;

public final class BehaviorTracker {

    private static final Deque<Long> recentIntervals = new ArrayDeque<>();
    private static final int WINDOW = 40;
    private static long lastHitAt = 0L;

    public static void recordHit(long now) {
        if (lastHitAt != 0L) {
            recentIntervals.addLast(now - lastHitAt);
            if (recentIntervals.size() > WINDOW) recentIntervals.removeFirst();
        }
        lastHitAt = now;
    }

    /** Средний интервал — для HUD. */
    public static double meanInterval() {
        if (recentIntervals.isEmpty()) return Config.get().attackIntervalMinMs;
        long sum = 0;
        for (long v : recentIntervals) sum += v;
        return (double) sum / recentIntervals.size();
    }

    /** Дисперсия интервалов — для HUD (должна быть 20-60 мс, не 4000). */
    public static double stdInterval() {
        if (recentIntervals.size() < 2) return 20.0;
        double mean = meanInterval();
        double sum = 0;
        for (long v : recentIntervals) sum += (v - mean) * (v - mean);
        return Math.sqrt(sum / recentIntervals.size());
    }
}
