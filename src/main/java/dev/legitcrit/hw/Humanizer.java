package dev.legitcrit.hw;

import net.minecraft.client.network.ClientPlayerEntity;

import java.util.Random;

public final class Humanizer {

    private static final Random RNG = new Random();

    /** Джиттер в миллисекундах: base ± range. */
    public static long jitterMs(long base, int range) {
        if (range <= 0) return base;
        return base + RNG.nextInt(range * 2 + 1) - range;
    }

    /** Джиттер в double: base ± range. */
    public static double jitterDouble(double base, double range) {
        if (range <= 0) return base;
        return base + (RNG.nextDouble() * 2.0 - 1.0) * range;
    }

    /** 6% ± 1% падений пропускаем. */
    public static boolean shouldSkipFall() {
        double chance = jitterDouble(Config.get().skipFallChance, 0.01);
        return RNG.nextDouble() < Math.max(0.0, Math.min(1.0, chance));
    }

    /** Задержка от входа в падение: 0..fallDelayMaxMs с джиттером ±3 мс. */
    public static long getFallDelay(ClientPlayerEntity me) {
        long max = Config.get().fallDelayMaxMs;
        if (max <= 0) return 0;
        long base = (long) (RNG.nextDouble() * (max + 1));
        return Math.max(0L, jitterMs(base, 3));
    }

    /** Интервал между ударами с джиттером ±4 мс. */
    public static long getAttackInterval() {
        Config c = Config.get();
        long min = c.attackIntervalMinMs;
        long max = c.attackIntervalMaxMs;
        long base = min + (long) (RNG.nextDouble() * (max - min + 1));
        return Math.max(1L, jitterMs(base, 4));
    }

    /** Второй уровень мисов: 6% ± 1%. */
    public static boolean shouldMiss() {
        double chance = jitterDouble(Config.get().missChance, 0.01);
        return RNG.nextDouble() < Math.max(0.0, Math.min(1.0, chance));
    }

    /** Смещения прицела: ±aimOffsetBlocks с джиттером ±0.02. */
    public static double getAimOffsetX() {
        return jitterDouble(0.0, Config.get().aimOffsetBlocks) + jitterDouble(0.0, 0.02);
    }

    public static double getAimOffsetY() {
        return jitterDouble(0.0, Config.get().aimOffsetBlocks) + jitterDouble(0.0, 0.02);
    }

    public static double getAimOffsetZ() {
        return jitterDouble(0.0, Config.get().aimOffsetBlocks) + jitterDouble(0.0, 0.02);
    }

    /** Задержка смены цели: min..max с джиттером ±5 мс. */
    public static long getTargetSwitchDelay() {
        Config c = Config.get();
        long base = c.targetSwitchMinMs
                + (long) (RNG.nextDouble() * (c.targetSwitchMaxMs - c.targetSwitchMinMs + 1));
        return Math.max(1L, jitterMs(base, 5));
    }

    /** Плавающий minDot: base ± 0.005. */
    public static double getMinDot() {
        return Math.max(0.5, Math.min(0.999, jitterDouble(Config.get().minDot, 0.005)));
    }

    /** Плавающий reach: base ± 0.03. */
    public static double getReach() {
        return Math.max(1.0, Config.get().reach + jitterDouble(0.0, 0.03));
    }
}
