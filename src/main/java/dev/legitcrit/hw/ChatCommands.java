package dev.legitcrit.hw;

import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;

public final class ChatCommands {

    private static void msg(String s) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null) mc.player.sendMessage(Text.literal("§b[LC] §r" + s), false);
    }

    /** true — команда обработана и не должна уйти на сервер. */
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
            msg("Recording... hit an AFK player, then /replay stop");
            return true;
        }
        if (m.equals("/replay stop")) {
            if (!Recorder.isRecording()) { msg("Not recording"); return true; }
            ReplayProfile p = Recorder.stop();
            msg(String.format("Profile saved: intervals=%d mean=%.0fms std=%.0fms dots=%d",
                    p.intervals.length, p.meanInterval, p.stdInterval, p.dots.length));
            return true;
        }
        if (m.equals("/replay use")) {
            ReplayProfile p = ProfileManager.load();
            if (p == null || p.samples == 0) { msg("No profile. Do /replay record first"); return true; }
            ProfileManager.setActive(p);
            ProfileManager.setUsing(true);
            msg(String.format("Replay ON (mean=%.0fms std=%.0fms)", p.meanInterval, p.stdInterval));
            return true;
        }
        if (m.equals("/replay off")) {
            ProfileManager.setUsing(false);
            msg("Replay OFF (default humanizer)");
            return true;
        }
        if (m.equals("/replay show")) {
            ReplayProfile p = ProfileManager.getActive();
            if (p == null) p = ProfileManager.load();
            if (p == null) { msg("No profile"); return true; }
            msg(String.format("samples=%d intervals=%d mean=%.0fms std=%.0fms meanDot=%.3f",
                    p.samples, p.intervals.length, p.meanInterval, p.stdInterval, p.meanDot));
            return true;
        }
        return false;
    }
}
