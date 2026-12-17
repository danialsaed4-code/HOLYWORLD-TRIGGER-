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
        double chance = jitterDouble(Config.get().skipFallChance, 0.005);
        return RNG.nextDouble() < Math.max(0.0, Math.min(1.0, chance));
    }

    public static long getFallDelay(ClientPlayerEntity me) {
        long max = Config.get().fallDelayMaxMs;
        if (max <= 0) return 0;
        long base = (long) (RNG.nextDouble() * (max + 1));
        return Math.max(0L, jitterMs(base, 2));
    }

    public static long getAttackInterval() {
        if (ProfileManager.isUsing()) {
            long v = ProfileManager.getActive().sampleInterval();
            return Math.min(v, 140);
        }
        Config c = Config.get();
        long min = c.attackIntervalMinMs;
        long max = c.attackIntervalMaxMs;
        long base = min + (long) (RNG.nextDouble() * (max - min + 1));
        return Math.max(1L, jitterMs(base, 4));
    }

    public static boolean shouldMiss() {
        double chance = jitterDouble(Config.get().missChance, 0.005);
        return RNG.nextDouble() < Math.max(0.0, Math.min(1.0, chance));
    }

    public static boolean shouldSplash() {
        double chance = jitterDouble(Config.get().splashChance, 0.005);
        return RNG.nextDouble() < Math.max(0.0, Math.min(1.0, chance));
    }

    public static double getAimOffsetX() {
        return jitterDouble(0.0, Config.get().aimOffsetBlocks) + jitterDouble(0.0, 0.02);
    }

    public static double getAimOffsetY() {
        return jitterDouble(0.0, Config.get().aimOffsetBlocks) + jitterDouble(0.0, 0.02);
    }

    public static double getAimOffsetZ() {
        return jitterDouble(0.0, Config.get().aimOffsetBlocks) + jitterDouble(0.0, 0.02);
    }

    public static long getTargetSwitchDelay() {
        Config c = Config.get();
        long base = c.targetSwitchMinMs
                + (long) (RNG.nextDouble() * (c.targetSwitchMaxMs - c.targetSwitchMinMs + 1));
        return Math.max(1L, jitterMs(base, 5));
    }

    public static double getMinDot() {
        if (ProfileManager.isUsing()) {
            return Math.min(ProfileManager.getActive().sampleMinDot(), 0.90);
        }
        return Math.max(0.5, Math.min(0.999, jitterDouble(Config.get().minDot, 0.005)));
    }

    public static double getReach() {
        return Math.max(1.0, Config.get().reach + jitterDouble(0.0, 0.03));
    }
}
