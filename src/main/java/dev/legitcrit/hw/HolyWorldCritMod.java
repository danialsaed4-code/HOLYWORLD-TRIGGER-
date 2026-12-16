package dev.legitcrit.hw;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

public class HolyWorldCritMod implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        Config.get();
        LegitCritHud.register();
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null) return;
            CritController.tick();
        });
    }
}
