package dev.legitcrit.hw;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;

import java.util.Random;

public final class CritController {

    private static final MinecraftClient MC = MinecraftClient.getInstance();
    private static final Random RNG = new Random();

    private static long lastPosChangeAt = 0L;
    private static Vec3d lastPos = null;
    private static long pauseUntil = 0L;
    private static long lastSwingAt = 0L;

    public static void tick() {
        Config c = Config.get();
        if (!c.triggerEnabled) return;
        if (MC.player == null || MC.world == null) return;
        if (MC.currentScreen != null) return;

        ClientPlayerEntity me = MC.player;
        long now = System.currentTimeMillis();

        // Anti-AFK: если стоишь на месте > antiAfkMs — не бьём.
        Vec3d pos = me.getPos();
        if (lastPos == null || pos.squaredDistanceTo(lastPos) > 0.01) {
            lastPos = pos;
            lastPosChangeAt = now;
        }
        if (c.antiAfkMs > 0 && now - lastPosChangeAt > c.antiAfkMs) return;

        // Требуем зажатую ЛКМ (как Cortex).
        boolean attackHeld = MC.options.attackKey.isPressed();
        if (c.requireAttackKey && !attackHeld) return;

        if (now < pauseUntil) return;
        if (RNG.nextDouble() < c.pauseChance) {
            pauseUntil = now + c.pauseMinMs + RNG.nextInt((int) Math.max(1, c.pauseMaxMs - c.pauseMinMs));
            return;
        }

        if (me.isUsingItem()) return;
        if (!c.weaponPreference.isEmpty() && !isPreferredWeapon(me.getMainHandStack(), c)) return;

        CritDetector.update(me);

        Entity target = TargetSelector.select(me);

        // Взмахи в воздух, если цели нет (имитация спама).
        if (target == null) {
            if (attackHeld && now - lastSwingAt > 120 + RNG.nextInt(120)
                    && RNG.nextDouble() < c.airSwingChance) {
                me.swingHand(Hand.MAIN_HAND);
                lastSwingAt = now;
            }
            return;
        }

        String name = target.getName().getString();
        if (!c.whitelist.isEmpty() && !c.whitelist.contains(name)) return;
        if (c.blacklist.contains(name)) return;

        if (!CombatState.canAttack(now)) return;
        if (!CombatState.canSwitchTo(target, now)) return;

        boolean inFall = me.getVelocity().y < 0.0 && !me.isOnGround();

        if (inFall) {
            // Крит-фаза.
            if (!CritDetector.shouldHitNow(now)) return;
            if (Humanizer.shouldMiss() || Humanizer.shouldSplash()) {
                me.swingHand(Hand.MAIN_HAND);
                CritDetector.markMissed();
                return;
            }
            if (isInReach(me, target, c)) {
                MC.interactionManager.attackEntity(me, target);
                me.swingHand(Hand.MAIN_HAND);
                CombatState.recordAttack(now);
                CritDetector.markHit();
                BehaviorTracker.recordHit(now);
            }
            return;
        }

        // На земле — обычный удар с шансом normalHitChance.
        if (c.normalHitChance > 0 && RNG.nextDouble() < c.normalHitChance) {
            if (isInReach(me, target, c)) {
                MC.interactionManager.attackEntity(me, target);
                me.swingHand(Hand.MAIN_HAND);
                CombatState.recordAttack(now);
                BehaviorTracker.recordHit(now);
            }
        }
    }

    public static void reset() {
        CritDetector.reset();
        CombatState.reset();
        lastPos = null;
        lastPosChangeAt = 0L;
        pauseUntil = 0L;
        lastSwingAt = 0L;
    }

    private static boolean isPreferredWeapon(ItemStack stack, Config c) {
        String id = stack.getItem().toString();
        String full = id.contains(":") ? id : "minecraft:" + id;
        return c.weaponPreference.contains(full);
    }

    private static boolean isInReach(ClientPlayerEntity me, Entity target, Config c) {
        return me.getPos().distanceTo(target.getPos()) <= c.reach;
    }
}
