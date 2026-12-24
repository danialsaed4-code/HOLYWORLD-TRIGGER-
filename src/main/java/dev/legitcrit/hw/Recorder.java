package dev.legitcrit.hw;

import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;

import java.util.ArrayList;
import java.util.List;

public final class Recorder {

    private static boolean recording = false;
    private static long lastAttackAt = 0L;
    private static long targetAppearedAt = 0L;
    private static long fallStartAt = 0L;

    private static final List<Long> intervals = new ArrayList<>();
    private static final List<Double> dots = new ArrayList<>();
    private static final List<Long> reactions = new ArrayList<>();
    private static final List<Long> fallDelays = new ArrayList<>();

    private static int attackCount = 0;

    public static boolean isRecording() { return recording; }
    public static int count() { return attackCount; }

    public static void start() {
        recording = true;
        intervals.clear();
        dots.clear();
        reactions.clear();
        fallDelays.clear();
        lastAttackAt = 0L;
        targetAppearedAt = 0L;
        fallStartAt = 0L;
        attackCount = 0;
    }

    public static void tick(ClientPlayerEntity player) {
        if (!recording) return;
        if (player == null || player.getWorld() == null) return;

        boolean found = false;
        var eye = player.getEyePos();
        var look = player.getRotationVec(1.0f);
        var box = player.getBoundingBox().expand(6.0);

        for (Entity e : player.getWorld().getOtherEntities(player, box)) {
            if (!(e instanceof PlayerEntity)) continue;
            if (!(e instanceof LivingEntity le) || !le.isAlive()) continue;

            var toTarget = e.getPos().add(0, e.getHeight() * 0.5, 0).subtract(eye);
            double dist = toTarget.length();
            if (dist > 4.0 || dist < 0.1) continue;
            double dot = toTarget.normalize().dotProduct(look);
            if (dot > 0.90) { found = true; break; }
        }

        if (found && targetAppearedAt == 0L) {
            targetAppearedAt = System.currentTimeMillis();
        }
        if (!found) targetAppearedAt = 0L;

        boolean nowFalling = player.getVelocity().y < 0.0
                && !player.isOnGround()
                && player.fallDistance > 0.0f;

        if (nowFalling && fallStartAt == 0L) {
            fallStartAt = System.currentTimeMillis();
        }
        if (!nowFalling) {
            fallStartAt = 0L;
        }
    }

    public static void onManualAttack(PlayerEntity player, Entity target) {
        if (!recording) return;
        if (!(target instanceof LivingEntity)) return;

        long now = System.currentTimeMillis();
        attackCount++;

        if (lastAttackAt != 0L) {
            long dt = now - lastAttackAt;
            if (dt > 40 && dt < 2000) intervals.add(dt);
        }
        lastAttackAt = now;

        if (targetAppearedAt != 0L) {
            long r = now - targetAppearedAt;
            if (r > 50 && r < 1500) reactions.add(r);
            targetAppearedAt = 0L;
        }

        if (fallStartAt != 0L && player.fallDistance > 0.0f) {
            long fd = now - fallStartAt;
            if (fd >= 0 && fd < 300) fallDelays.add(fd);
            fallStartAt = 0L;
        }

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
        p.reactions = reactions.stream().mapToLong(Long::longValue).toArray();
        p.fallDelays = fallDelays.stream().mapToLong(Long::longValue).toArray();
        p.recompute();
        return p;
    }
}
