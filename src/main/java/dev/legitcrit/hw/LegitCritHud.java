package dev.legitcrit.hw;

import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;

public final class LegitCritHud {
    public static void register() {
        HudRenderCallback.EVENT.register((drawContext, tickCounter) -> {
            if (!Config.get().hud) return;
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.player == null || mc.getDebugHud().shouldShowDebugHud()) return;
            String line = String.format("LegitCrit | CPS~%.1f | std=%.0fms",
                    1000.0 / BehaviorTracker.meanInterval(),
                    BehaviorTracker.stdInterval());
            drawContext.drawText(mc.textRenderer, line, 6, 6, 0xFFFFFF, true);
        });
    }
}
