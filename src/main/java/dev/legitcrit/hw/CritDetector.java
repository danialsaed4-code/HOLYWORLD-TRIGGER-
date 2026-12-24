package dev.legitcrit.hw;

import net.minecraft.client.network.ClientPlayerEntity;

public final class CritDetector {

    private static boolean falling = false;
    private static boolean wasFalling = false;
    private static boolean hitThisFall = false;
    private static long fallStartAt = 0L;
    private static long fallDelay = 0L;

    public static void update(ClientPlayerEntity me) {
        boolean nowFalling = me.getVelocity().y < 0.0
                && !me.isOnGround()
                && me.fallDistance > 0.0f;

        if (nowFalling && !wasFalling) {
            fallStartAt = System.currentTimeMillis();
            hitThisFall = false;
            fallDelay = Humanizer.getFallDelay(me);
        }

        if (!nowFalling && wasFalling) {
            hitThisFall = false;
            fallStartAt = 0L;
            fallDelay = 0L;
        }

        wasFalling = nowFalling;
        falling = nowFalling;
    }

    public static boolean shouldHitNow(long now) {
        if (!falling) return false;
        if (hitThisFall) return false;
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
        hitThisFall = true;
    }

    public static void reset() {
        falling = false;
        wasFalling = false;
        hitThisFall = false;
        fallStartAt = 0L;
        fallDelay = 0L;
    }
}
