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
    private static long lastDamageAt = 0L;
    private static long lastTargetChangeAt = 0L;
    private static long pendingJumpUntil = 0L;
    private static long pauseUntil = 0L;
    private static boolean jumpRequested = false;
    private static Entity lastTarget = null;

    public static boolean shouldJumpNow(ClientPlayerEntity self) {
        if (!jumpRequested) return false;
        if (System.currentTimeMillis() > pendingJumpUntil) {
            jumpRequested = false;
            return false;
        }
        return self.isOnGround();
    }

    public static void consumeJump() {
        jumpRequested = false;
    }

    public static void onLocalPlayerDamaged() {
        lastDamageAt = System.currentTimeMillis();
    }

    public static void tick() {
        Config c = Config.get();
        if (MC.player == null || MC.world == null) return;
        if (MC.currentScreen != null) return;
        if (!MC.options.attackKey.isPressed()) return;

        ClientPlayerEntity me = MC.player;
        long now = System.currentTimeMillis();

        if (now - lastDamageAt < c.knockbackImmunityMinMs
                + RNG.nextInt((int) Math.max(1, c.knockbackImmunityMaxMs - c.knockbackImmunityMinMs))) {
            return;
        }

        if (now < pauseUntil) return;
        if (RNG.nextDouble() < c.pauseChance) {
            pauseUntil = now + c.pauseMinMs + RNG.nextInt((int) Math.max(1, c.pauseMaxMs - c.pauseMinMs));
            return;
        }

        if (me.isUsingItem()) return;

        if (!c.weaponPreference.isEmpty() && !isPreferredWeapon(me.getMainHandStack(), c)) return;

        long interval = BehaviorTracker.nextInterval();
        if (now - lastClickAt < interval) return;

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

        boolean canCritNow = me.fallDistance > 0.0f && !me.isOnGround();

        if (c.critOnly) {
            if (!canCritNow) {
                if (me.isOnGround() && RNG.nextDouble() < c.critChance) {
                    jumpRequested = true;
                    pendingJumpUntil = now + BehaviorTracker.nextLead();
                }
                return;
            }
            if (isInReach(me, target, c)) {
                MC.interactionManager.attackEntity(me, target);
                me.swingHand(Hand.MAIN_HAND);
                lastClickAt = now;
                BehaviorTracker.recordHit(now);
            }
            return;
        }

        if (canCritNow && isInReach(me, target, c)) {
            MC.interactionManager.attackEntity(me, target);
            me.swingHand(Hand.MAIN_HAND);
            lastClickAt = now;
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
