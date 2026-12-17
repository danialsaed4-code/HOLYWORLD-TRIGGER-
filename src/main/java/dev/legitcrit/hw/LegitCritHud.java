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

            // Кейбинд переключения триггера (по умолчанию R, ключ 82)
            long window = mc.getWindow().getHandle();
            boolean nowPressed = GLFW.glfwGetKey(window, Config.get().toggleKey) == GLFW.GLFW_PRESS;
            if (nowPressed && !wasPressed) {
                Config.get().triggerEnabled = !Config.get().triggerEnabled;
                Config.save();
            }
            wasPressed = nowPressed;

            if (!Config.get().hud) return;

            int x = 6;
            int y = 6;

            String status = Config.get().triggerEnabled ? "ON" : "OFF";
            String base = "LegitCrit [" + status + "]";
            drawContext.drawText(mc.textRenderer, base, x, y, 0xFFFFFF, true);
            x += mc.textRenderer.getWidth(base + " ");

            if (Recorder.isRecording()) {
                drawContext.drawText(mc.textRenderer, "REC", x, y, 0xFF5555, true);
                x += mc.textRenderer.getWidth("REC ");
            }

            String rest = String.format("| CPS~%.1f | std=%.0fms",
                    1000.0 / BehaviorTracker.meanInterval(),
                    BehaviorTracker.stdInterval());
            drawContext.drawText(mc.textRenderer, rest, x, y, 0xFFFFFF, true);
        });
    }
}
