package dev.legitcrit.hw;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.Team;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

import java.util.Random;

public final class CritController {

    private static final MinecraftClient MC = MinecraftClient.getInstance();
    private static final Random RNG = new Random();

    // --- Сессионное состояние ---
    private static long lastClickAt = 0L;
    private static long lastTargetChangeAt = 0L;
    private static long lastDamageAt = 0L;
    private static long pauseUntil = 0L;
    private static long targetEnteredZoneAt = 0L;
    private static long burstUntil = 0L;
    private static long missRecoverUntil = 0L;
    private static int burstLeft = 0;
    private static Entity lastTarget = null;
    private static Entity lastSeenTarget = null;
    private static boolean hitThisFall = false;
    private static long fallStartedAt = 0L;
    private static boolean fallSkipped = false;

    // --- Человеческие вероятности ---
    private static final double SKIP_FALL_CHANCE   = 0.45; // пропуск падения
    private static final double MISS_CHANCE        = 0.12; // промах
    private static final double BURST_CHANCE       = 0.25; // серия
    private static final double PAUSE_CHANCE       = 0.10; // пауза
    private static final double LATE_CRIT_CHANCE   = 0.15; // поздний крит
    private static final double EARLY_CRIT_CHANCE  = 0.15; // ранний крит

    public static void tick() {
        Config c = Config.get();
        if (!c.triggerEnabled) return;
        if (MC.player == null || MC.world == null) return;
        if (MC.currentScreen != null) return;

        ClientPlayerEntity me = MC.player;
        long now = System.currentTimeMillis();

        // Реакция на кнокбэк: пауза после получения урона.
        if (now - lastDamageAt < 150 + RNG.nextInt(170)) return;

        boolean onGround = me.isOnGround();
        boolean falling  = me.getVelocity().y < 0.0 && !onGround;

        // Сброс на земле.
        if (onGround) {
            hitThisFall = false;
            fallStartedAt = 0L;
            fallSkipped = false;
            lastSeenTarget = null;
            targetEnteredZoneAt = 0L;
            return;
        }

        // Вход в падение.
        if (falling && fallStartedAt == 0L) {
            fallStartedAt = now;
            hitThisFall = false;
            fallSkipped = RNG.nextDouble() < SKIP_FALL_CHANCE;
        }

        if (!falling) return;
        if (hitThisFall || fallSkipped) return;

        // Пауза в серии.
        if (now < pauseUntil) return;
        if (now < missRecoverUntil) return;

        if (RNG.nextDouble() < PAUSE_CHANCE) {
            pauseUntil = now + 300 + RNG.nextInt(600);
            return;
        }

        if (me.isUsingItem()) return;
        if (!c.weaponPreference.isEmpty() && !isPreferredWeapon(me.getMainHandStack(), c)) return;

        Entity target = pickTarget(me, c);
        if (target == null) {
            lastSeenTarget = null;
            targetEnteredZoneAt = 0L;
            return;
        }

        // Реакция на появление цели в зоне.
        if (target != lastSeenTarget) {
            lastSeenTarget = target;
            targetEnteredZoneAt = now;
        }
        long reaction = 120 + RNG.nextInt(160); // 120-280 мс
        if (now - targetEnteredZoneAt < reaction) return;

        String name = target.getName().getString();
        if (!c.whitelist.isEmpty() && !c.whitelist.contains(name)) return;
        if (c.blacklist.contains(name)) return;

        // Смена цели.
        if (target != lastTarget) {
            if (now - lastTargetChangeAt < c.targetSwitchMinMs
                    + RNG.nextInt((int) Math.max(1, c.targetSwitchMaxMs - c.targetSwitchMinMs))) return;
            lastTarget = target;
            lastTargetChangeAt = now;
        }

        // Серия.
        if (burstLeft == 0 && RNG.nextDouble() < BURST_CHANCE) {
            burstLeft = 2 + RNG.nextInt(3);
            burstUntil = now + 600 + RNG.nextInt(600);
        }

        long interval;
        if (burstLeft > 0 && now < burstUntil) {
            interval = 110 + RNG.nextInt(40); // 6-9 CPS
        } else {
            interval = 140 + RNG.nextInt(60); // 4-7 CPS
        }
        if (now - lastClickAt < interval) return;

        // Промах.
        if (RNG.nextDouble() < MISS_CHANCE) {
            missRecoverUntil = now + 150 + RNG.nextInt(150);
            return;
        }

        // Тайминг крита: ранний / обычный / поздний.
        long sinceFall = now - fallStartedAt;
        long critDelay;
        double roll = RNG.nextDouble();
        if (roll < EARLY_CRIT_CHANCE) {
            critDelay = 40 + RNG.nextInt(40);       // 40-80 мс
        } else if (roll < EARLY_CRIT_CHANCE + LATE_CRIT_CHANCE) {
            critDelay = 200 + RNG.nextInt(200);     // 200-400 мс
        } else {
            critDelay = 80 + RNG.nextInt(140);      // 80-220 мс
        }
        if (sinceFall < critDelay) return;

        if (isInReach(me, target, c)) {
            MC.interactionManager.attackEntity(me, target);
            me.swingHand(Hand.MAIN_HAND);
            lastClickAt = now;
            hitThisFall = true;
            BehaviorTracker.recordHit(now);
            if (burstLeft > 0) burstLeft--;
        }
    }

    /** Вызывать при получении урона (пока не подключено — оставлено для хука). */
    public static void onLocalPlayerDamaged() {
        lastDamageAt = System.currentTimeMillis();
    }

    private static boolean isPreferredWeapon(ItemStack stack, Config c) {
        String id = stack.getItem().toString();
        String full = id.contains(":") ? id : "minecraft:" + id;
        return c.weaponPreference.contains(full);
    }

    private static Entity pickTarget(ClientPlayerEntity me, Config c) {
        Vec3d eye = me.getEyePos();
        Vec3d look = me.getRotationVec(1.0f);
        Entity best = null;
        double bestDot = c.minDot;

        for (Entity e : MC.world.getEntities()) {
            if (e == me || !(e instanceof PlayerEntity)) continue;
            if (!(e instanceof LivingEntity le) || !le.isAlive()) continue;
            if (isTeammate(me, (PlayerEntity) e)) continue;

            double ox = (RNG.nextDouble() - 0.5) * c.aimOffsetBlocks;
            double oy = (RNG.nextDouble() - 0.5) * c.aimOffsetBlocks;
            double oz = (RNG.nextDouble() - 0.5) * c.aimOffsetBlocks;
            BehaviorTracker.recordOffset(ox);

            Vec3d aimPoint = e.getPos().add(ox, e.getHeight() * c.hitboxCenterBias + oy, oz);
            Vec3d toTarget = aimPoint.subtract(eye);
            double dist = toTarget.length();
            if (dist > c.reach) continue;
            if (dist < 0.1) continue;

            double dot = toTarget.normalize().dotProduct(look);
            if (dot < bestDot) continue;

            HitResult hit = MC.world.raycast(new RaycastContext(
                    eye, aimPoint,
                    RaycastContext.ShapeType.COLLIDER,
                    RaycastContext.FluidHandling.NONE, me));
            if (hit.getType() != HitResult.Type.MISS) continue;

            bestDot = dot;
            best = e;
        }
        return best;
    }

    private static boolean isTeammate(PlayerEntity me, PlayerEntity other) {
        try {
            Scoreboard sb = MC.world.getScoreboard();
            Team t1 = sb.getScoreHolderTeam(me.getNameForScoreboard());
            Team t2 = sb.getScoreHolderTeam(other.getNameForScoreboard());
            return t1 != null && t1 == t2;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static boolean isInReach(ClientPlayerEntity me, Entity target, Config c) {
        return me.getPos().distanceTo(target.getPos()) <= c.reach;
    }
}
