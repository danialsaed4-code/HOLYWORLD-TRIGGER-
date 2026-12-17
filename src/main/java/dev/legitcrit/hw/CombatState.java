package dev.legitcrit.hw;

import net.minecraft.entity.Entity;

public final class CombatState {

    private static long lastAttackAt = 0L;
    private static long nextAttackEarliest = 0L;
    private static Entity lastTarget = null;
    private static long lastTargetChangeAt = 0L;
    private static long targetSwitchDelay = 0L;

    public static boolean canAttack(long now) {
        return now >= nextAttackEarliest;
    }

    public static boolean canSwitchTo(Entity target, long now) {
        if (target == lastTarget) return true;
        if (now - lastTargetChangeAt < targetSwitchDelay) return false;
        lastTarget = target;
        lastTargetChangeAt = now;
        targetSwitchDelay = Humanizer.getTargetSwitchDelay();
        return true;
    }

    public static void recordAttack(long now) {
        lastAttackAt = now;
        nextAttackEarliest = now + Humanizer.getAttackInterval();
    }

    public static void reset() {
        lastAttackAt = 0L;
        nextAttackEarliest = 0L;
        lastTarget = null;
        lastTargetChangeAt = 0L;
        targetSwitchDelay = 0L;
    }
}
