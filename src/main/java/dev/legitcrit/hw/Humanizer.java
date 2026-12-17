package dev.legitcrit.hw;

import net.minecraft.client.network.ClientPlayerEntity;

import java.util.Random;

public final class Humanizer {

    private static final Random RNG = new Random();

    /** 6% падений пропускаем — имитация «не попал в такт». */
    public static boolean shouldSkipFall() {
        return RNG.nextDouble() < Config.get().skipFallChance;
    }

    /** Задержка от входа в падение: 0..fallDelayMaxMs. Одна, не складывается. */
    public static long getFallDelay(ClientPlayerEntity me) {
        long max = Config.get().fallDelayMaxMs;
        if (max <= 0) return 0;
        return (long) (RNG.nextDouble() * (max + 1));
    }

    /** Интервал между ударами (если падения идут подряд). */
    public static long getAttackInterval() {
        Config c = Config.get();
        long min = c.attackIntervalMinMs;
        long max = c.attackIntervalMaxMs;
        return min + (long) (RNG.nextDouble() * (max - min + 1));
    }

    /** Второй уровень мисов — уже после выбора цели. */
    public static boolean shouldMiss() {
        return RNG.nextDouble() < Config.get().missChance;
    }

    public static double getAimOffsetX() {
        return (RNG.nextDouble() - 0.5) * Config.get().aimOffsetBlocks;
    }

    public static double getAimOffsetY() {
        return (RNG.nextDouble() - 0.5) * Config.get().aimOffsetBlocks;
    }

    public static double getAimOffsetZ() {
        return (RNG.nextDouble() - 0.5) * Config.get().aimOffsetBlocks;
    }

    /** Случайная задержка смены цели. */
    public static long getTargetSwitchDelay() {
        Config c = Config.get();
        return c.targetSwitchMinMs + (long) (RNG.nextDouble() * (c.targetSwitchMaxMs - c.targetSwitchMinMs + 1));
    }
}
