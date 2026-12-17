package dev.legitcrit.hw;

import net.minecraft.client.network.ClientPlayerEntity;

public final class CritDetector {

    private static boolean falling = false;
    private static boolean wasFalling = false;
    private static boolean hitThisFall = false;
    private static boolean skipThisFall = false;
    private static long fallStartAt = 0L;
    private static long fallDelay = 0L;

    /** Вызывать каждый тик до shouldHitNow. */
    public static void update(ClientPlayerEntity me) {
        boolean nowFalling = me.getVelocity().y < 0.0 && !me.isOnGround();

        if (nowFalling && !wasFalling) {
            // Вход в падение (апекс прыжка).
            fallStartAt = System.currentTimeMillis();
            hitThisFall = false;
            skipThisFall = Humanizer.shouldSkipFall();
            fallDelay = Humanizer.getFallDelay(me);
        }

        if (!nowFalling && wasFalling) {
            // Приземление — сброс.
            hitThisFall = false;
            skipThisFall = false;
            fallStartAt = 0L;
            fallDelay = 0L;
        }

        wasFalling = nowFalling;
        falling = nowFalling;
    }

    /** Готов ли бот бить прямо сейчас. */
    public static boolean shouldHitNow(long now) {
        if (!falling) return false;
        if (hitThisFall) return false;
        if (skipThisFall) return false;
        if (now - fallStartAt < fallDelay) return false;
        return true;
    }

    public static boolean isFalling() {
        return falling;
    }

    public static void markHit() {
        hitThisFall = true;
    }

    public static void markMissed() {
        hitThisFall = true; // попытка была — в этом падении больше не пробуем
    }

    public static void reset() {
        falling = false;
        wasFalling = false;
        hitThisFall = false;
        skipThisFall = false;
        fallStartAt = 0L;
        fallDelay = 0L;
    }
}
