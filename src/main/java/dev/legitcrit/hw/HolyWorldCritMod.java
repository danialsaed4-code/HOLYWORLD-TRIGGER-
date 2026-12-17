package dev.legitcrit.hw;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.InteractionResult;
import org.lwjgl.glfw.GLFW;

public class HolyWorldCritMod implements ClientModInitializer {

    private static KeyBinding openGuiKey;

    @Override
    public void onInitializeClient() {
        Config.get();
        LegitCritHud.register();

        // Чат-команды: /on, /off, /replay record|stop|use|off|show
        ClientSendMessageEvents.ALLOW_CHAT.register(message -> {
            if (ChatCommands.handle(message)) return false; // не отправлять на сервер
            return true;
        });

        // Запись ручных ударов (AttackEntityCallback)
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (world.isClient()) {
                Recorder.onManualAttack(player, entity);
            }
            return InteractionResult.PASS;
        });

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
