package dev.legitcrit.hw;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;

public final class CritController {

    private static final MinecraftClient MC = MinecraftClient.getInstance();

    public static void tick() {
        Config c = Config.get();
        if (!c.triggerEnabled) return;
        if (MC.player == null || MC.world == null) return;
        if (MC.currentScreen != null) return;

        ClientPlayerEntity me = MC.player;
        long now = System.currentTimeMillis();

        CritDetector.update(me);

        // Всегда только криты — без привязки к падению не бьём.
        if (!CritDetector.shouldHitNow(now)) return;

        if (!CombatState.canAttack(now)) return;
        if (me.isUsingItem()) return;
        if (!c.weaponPreference.isEmpty() && !isPreferredWeapon(me.getMainHandStack(), c)) return;

        Entity target = TargetSelector.select(me);
        if (target == null) return;

        String name = target.getName().getString();
        if (!c.whitelist.isEmpty() && !c.whitelist.contains(name)) return;
        if (c.blacklist.contains(name)) return;

        if (!CombatState.canSwitchTo(target, now)) return;

        // Мисс 6% + сплеш 4% — взмах без урона.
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
    }

    public static void reset() {
        CritDetector.reset();
        CombatState.reset();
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
