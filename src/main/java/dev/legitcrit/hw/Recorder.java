package dev.legitcrit.hw;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;

import java.util.ArrayList;
import java.util.List;

public final class Recorder {
    private static boolean recording = false;
    private static long lastAttackAt = 0L;
    private static final List<Long> intervals = new ArrayList<>();
    private static final List<Double> dots = new ArrayList<>();
    private static int attackCount = 0;

    public static boolean isRecording() { return recording; }

    public static void start() {
        recording = true;
        intervals.clear();
        dots.clear();
        lastAttackAt = 0L;
        attackCount = 0;
    }

    /** Вызывается из AttackEntityCallback при ручном ударе. */
    public static void onManualAttack(PlayerEntity player, Entity target) {
        if (!recording) return;
        if (!(target instanceof LivingEntity)) return;
        long now = System.currentTimeMillis();
        attackCount++;

        if (lastAttackAt != 0L) {
            long dt = now - lastAttackAt;
            if (dt > 40 && dt < 1000) intervals.add(dt);
        }
        lastAttackAt = now;

        var eye = player.getEyePos();
        var look = player.getRotationVec(1.0f);
        var targetPos = target.getPos().add(0, target.getHeight() * 0.5, 0);
        var toTarget = targetPos.subtract(eye);
        if (toTarget.length() > 0.1) {
            double dot = toTarget.normalize().dotProduct(look);
            dots.add(dot);
        }
    }

    public static ReplayProfile stop() {
        recording = false;
        ReplayProfile p = new ReplayProfile();
        p.intervals = intervals.stream().mapToLong(Long::longValue).toArray();
        p.dots = dots.stream().mapToDouble(Double::doubleValue).toArray();
        p.recompute();
        ProfileManager.save(p);
        return p;
    }

    public static int count() { return attackCount; }
}
