package dev.legitcrit.hw;

import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFW;

public final class LegitCritHud {
    private static boolean wasPressed = false;

    public static void register() {
        HudRenderCallback.EVENT.register((drawContext, tickCounter) -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.player == null) return;
            if (mc.getDebugHud().shouldShowDebugHud()) return;

            // Проверка кейбинда toggle
            long window = mc.getWindow().getHandle();
            boolean nowPressed = GLFW.glfwGetKey(window, Config.get().toggleKey) == GLFW.GLFW_PRESS;
            if (nowPressed && !wasPressed) {
                Config.get().triggerEnabled = !Config.get().triggerEnabled;
                Config.save();
            }
            wasPressed = nowPressed;

            if (!Config.get().hud) return;

            String status = Config.get().triggerEnabled ? "ON" : "OFF";
            String line = String.format("LegitCrit [%s] | CPS~%.1f | std=%.0fms",
                    status,
                    1000.0 / BehaviorTracker.meanInterval(),
                    BehaviorTracker.stdInterval());
            drawContext.drawText(mc.textRenderer, line, 6, 6, 0xFFFFFF, true);
        });
    }
}
