package dev.legitcrit.hw;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class ProfileManager {
    private static ReplayProfile active = null;
    private static boolean usingProfile = false;

    public static ReplayProfile getActive() { return active; }
    public static boolean isUsing() { return usingProfile && active != null && active.samples > 0; }
    public static void setUsing(boolean v) { usingProfile = v; }
    public static void setActive(ReplayProfile p) { active = p; }

    public static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("legitcrit-profile.json");
    }

    public static void save(ReplayProfile p) {
        Gson gson = new GsonBuilder().setPrettyPrinting().create();
        try {
            Files.createDirectories(path().getParent());
            Files.writeString(path(), gson.toJson(p));
        } catch (IOException e) {
            System.err.println("[LegitCritHW] profile save failed: " + e);
        }
    }

    public static ReplayProfile load() {
        Gson gson = new GsonBuilder().setPrettyPrinting().create();
        try {
            if (Files.exists(path())) {
                ReplayProfile p = gson.fromJson(Files.readString(path()), ReplayProfile.class);
                if (p != null) { p.recompute(); return p; }
            }
        } catch (IOException e) {
            System.err.println("[LegitCritHW] profile load failed: " + e);
        }
        return null;
    }
}
