package dev.legitcrit.hw;

import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;

import java.util.Map;

public final class ChatCommands {

    private static void msg(String s) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null) mc.player.sendMessage(Text.literal("§b[LC] §r" + s), false);
    }

    public static boolean handle(String message) {
        if (message == null) return false;
        String m = message.trim().toLowerCase();

        if (m.equals("/on") || m.equals("/trigger on")) {
            Config.get().triggerEnabled = true;
            Config.save();
            msg("Trigger ON");
            return true;
        }
        if (m.equals("/off") || m.equals("/trigger off")) {
            Config.get().triggerEnabled = false;
            Config.save();
            msg("Trigger OFF");
            return true;
        }
        if (m.equals("/replay record")) {
            Config.get().triggerEnabled = false;
            Config.save();
            Recorder.start();
            msg("Recording... hit an AFK/moving target, then /replay stop");
            return true;
        }
        if (m.equals("/replay stop")) {
            if (!Recorder.isRecording()) { msg("Not recording"); return true; }
            ReplayProfile p = Recorder.stop();
            ProfileManager.save("last", p);
            msg(String.format("Saved as 'last': intervals=%d mean=%.0fms std=%.0fms reactions=%d",
                    p.intervals.length, p.meanInterval, p.stdInterval, p.reactions.length));
            return true;
        }
        if (m.startsWith("/replay use ")) {
            String name = m.substring("/replay use ".length()).trim();
            if (ProfileManager.get(name) == null) { msg("No profile: " + name); return true; }
            ProfileManager.setActive(name);
            msg("Replay ON: " + name);
            return true;
        }
        if (m.equals("/replay off")) {
            ProfileManager.setUsing(false);
            msg("Replay OFF");
            return true;
        }
        if (m.equals("/replay list")) {
            Map<String, ReplayProfile> all = ProfileManager.loadAll();
            if (all.isEmpty()) { msg("No profiles"); return true; }
            for (String name : all.keySet()) {
                ReplayProfile p = all.get(name);
                msg(String.format("%s | samples=%d mean=%.0fms std=%.0fms reaction=%.0fms",
                        name, p.samples, p.meanInterval, p.stdInterval, p.meanReaction));
            }
            return true;
        }
        return false;
    }
}
