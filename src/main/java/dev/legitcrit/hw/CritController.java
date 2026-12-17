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

    private static long lastClickAt = 0L;
    private static long lastTargetChangeAt = 0L;
    private static Entity lastTarget = null;
    private static boolean hitThisFall = false;

    public static void tick() {
        Config c = Config.get();
        if (!c.triggerEnabled) return;
        if (MC.player == null || MC.world == null) return;
        if (MC.currentScreen != null) return;

        ClientPlayerEntity me = MC.player;
        long now = System.currentTimeMillis();

        // На земле — сбрасываем флаг, ждём следующее падение.
        if (me.isOnGround()) {
            hitThisFall = false;
            return;
        }

        // Бьём только когда падаем вниз (крит-фаза).
        boolean falling = me.getVelocity().y < 0.0;
        if (!falling) return;

        // Один удар на падение.
        if (hitThisFall) return;

        // Минимальный интервал между ударами (человечный CPS ~8-11).
        if (now - lastClickAt < 90 + RNG.nextInt(50)) return;

        if (me.isUsingItem()) return;
        if (!c.weaponPreference.isEmpty() && !isPreferredWeapon(me.getMainHandStack(), c)) return;

        Entity target = pickTarget(me, c);
        if (target == null) return;

        String name = target.getName().getString();
        if (!c.whitelist.isEmpty() && !c.whitelist.contains(name)) return;
        if (c.blacklist.contains(name)) return;

        if (target != lastTarget) {
            if (now - lastTargetChangeAt < c.targetSwitchMinMs
                    + RNG.nextInt((int) Math.max(1, c.targetSwitchMaxMs - c.targetSwitchMinMs))) return;
            lastTarget = target;
            lastTargetChangeAt = now;
        }

        if (RNG.nextDouble() < c.missChance) return;

        if (isInReach(me, target, c)) {
            MC.interactionManager.attackEntity(me, target);
            me.swingHand(Hand.MAIN_HAND);
            lastClickAt = now;
            hitThisFall = true;
            BehaviorTracker.recordHit(now);
        }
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
