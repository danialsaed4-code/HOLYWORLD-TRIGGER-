package dev.legitcrit.hw;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public class HolyWorldCritMod implements ClientModInitializer {

    private static KeyBinding openGuiKey;

    @Override
    public void onInitializeClient() {
        Config.get();
        LegitCritHud.register();

        openGuiKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.legitcrithw.gui",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT,
                "LegitCrit HW"
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null) return;
            while (openGuiKey.wasPressed()) {
                client.setScreen(new LegitCritGui());
            }
            CritController.tick();
        });
    }
}
