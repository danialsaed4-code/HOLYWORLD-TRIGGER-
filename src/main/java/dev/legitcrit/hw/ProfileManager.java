package dev.legitcrit.hw;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

public final class ProfileManager {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type MAP_TYPE = new TypeToken<Map<String, ReplayProfile>>() {}.getType();

    private static Map<String, ReplayProfile> profiles = null;
    private static ReplayProfile active = null;
    private static boolean usingProfile = false;
    private static String activeName = null;

    public static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("legitcrit-profiles.json");
    }

    public static Map<String, ReplayProfile> loadAll() {
        if (profiles != null) return profiles;
        if (Files.exists(path())) {
            try {
                Map<String, ReplayProfile> m = GSON.fromJson(Files.readString(path()), MAP_TYPE);
                if (m != null) {
                    m.values().forEach(ReplayProfile::recompute);
                    profiles = m;
                    return profiles;
                }
            } catch (Exception e) {
                System.err.println("[LegitCritHW] profiles load failed: " + e);
            }
        }
        profiles = new LinkedHashMap<>();
        return profiles;
    }

    public static void saveAll() {
        try {
            Files.createDirectories(path().getParent());
            Files.writeString(path(), GSON.toJson(loadAll()));
        } catch (IOException e) {
            System.err.println("[LegitCritHW] profiles save failed: " + e);
        }
    }

    public static void save(String name, ReplayProfile p) {
        p.name = name;
        p.recordedAt = System.currentTimeMillis();
        p.recompute();
        loadAll().put(name, p);
        saveAll();
    }

    public static void delete(String name) {
        loadAll().remove(name);
        if (name.equals(activeName)) {
            clearActive();
        }
        saveAll();
    }

    public static ReplayProfile get(String name) {
        return loadAll().get(name);
    }

    public static void setActive(String name) {
        ReplayProfile p = get(name);
        if (p == null) return;
        active = p;
        activeName = name;
        usingProfile = true;
    }

    public static void clearActive() {
        usingProfile = false;
        active = null;
        activeName = null;
    }

    public static ReplayProfile getActive() { return active; }
    public static String getActiveName() { return activeName; }
    public static boolean isUsing() { return usingProfile && active != null && active.samples > 0; }
    public static void setUsing(boolean v) { usingProfile = v; }
    public static void setActiveProfile(ReplayProfile p) { active = p; }
}
