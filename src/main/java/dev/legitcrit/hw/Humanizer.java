package dev.legitcrit.hw;

import net.minecraft.client.network.ClientPlayerEntity;

import java.util.Random;

public final class Humanizer {

    private static final Random RNG = new Random();

    public static long jitterMs(long base, int range) {
        if (range <= 0) return base;
        return base + RNG.nextInt(range * 2 + 1) - range;
    }

    public static double jitterDouble(double base, double range) {
        if (range <= 0) return base;
        return base + (RNG.nextDouble() * 2.0 - 1.0) * range;
    }

    public static boolean shouldSkipFall() {
        return false;
    }

    public static long getFallDelay(ClientPlayerEntity me) {
        if (ProfileManager.isUsing()) {
            return ProfileManager.getActive().sampleFallDelay();
        }
        long max = Config.get().fallDelayMaxMs;
        if (max <= 0) return 0;
        long base = (long) (RNG.nextDouble() * (max + 1));
        return Math.max(0L, jitterMs(base, 2));
    }

    public static long getAttackInterval() {
        if (ProfileManager.isUsing()) {
            return ProfileManager.getActive().sampleInterval();
        }
        return 0;
    }

    public static boolean shouldMiss() {
        return false;
    }

    public static boolean shouldSplash() {
        return false;
    }

    public static double getAimOffsetX() { return 0.0; }
    public static double getAimOffsetY() { return 0.0; }
    public static double getAimOffsetZ() { return 0.0; }

    public static long getTargetSwitchDelay() {
        if (ProfileManager.isUsing()) return 50;
        return 0;
    }

    public static double getMinDot() {
        if (ProfileManager.isUsing()) {
            return ProfileManager.getActive().sampleMinDot();
        }
        return 0.985;
    }

    public static double getReach() {
        return Config.get().reach;
    }
}
