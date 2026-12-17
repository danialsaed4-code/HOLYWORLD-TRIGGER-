package dev.legitcrit.hw;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public final class Config {
    public double reach = 2.95;
    public double minDot = 0.945;
    public boolean critOnly = true;
    public boolean triggerEnabled = true;   // trigger-бот вкл/выкл
    public int toggleKey = 82;              // GLFW_KEY_R = 82
    public double critChance = 0.82;
    public double missChance = 0.06;
    public double pauseChance = 0.10;
    public long pauseMinMs = 300;
    public long pauseMaxMs = 900;
    public long clickBaseMs = 150;
    public long clickJitterMs = 25;
    public long clickMinMs = 130;
    public long clickMaxMs = 210;
    public long jumpLeadMinMs = 45;
    public long jumpLeadMaxMs = 85;
    public long targetSwitchMinMs = 90;
    public long targetSwitchMaxMs = 220;
    public double aimOffsetBlocks = 0.35;
    public double hitboxCenterBias = 0.5;
    public List<String> whitelist = List.of();
    public List<String> blacklist = List.of();
    public List<String> weaponPreference = List.of();
    public boolean hud = true;

    private static Config INSTANCE;

    public static Config get() {
        if (INSTANCE == null) INSTANCE = load();
        return INSTANCE;
    }

    public static void save() {
        Path p = FabricLoader.getInstance().getConfigDir().resolve("legitcrit-hw.json");
        Gson gson = new GsonBuilder().setPrettyPrinting().create();
        try {
            Files.createDirectories(p.getParent());
            Files.writeString(p, gson.toJson(INSTANCE != null ? INSTANCE : new Config()));
        } catch (IOException e) {
            System.err.println("[LegitCritHW] config save failed: " + e);
        }
    }

    private static Config load() {
        Path p = FabricLoader.getInstance().getConfigDir().resolve("legitcrit-hw.json");
        Gson gson = new GsonBuilder().setPrettyPrinting().create();
        try {
            if (Files.exists(p)) {
                Config c = gson.fromJson(Files.readString(p), Config.class);
                if (c != null) return c;
            }
        } catch (IOException e) {
            System.err.println("[LegitCritHW] config load failed: " + e);
        }
        Config c = new Config();
        INSTANCE = c;
        save();
        return c;
    }
}
