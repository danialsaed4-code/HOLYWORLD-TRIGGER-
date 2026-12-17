package dev.legitcrit.hw;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public final class Config {
    public double reach = 3.0;
    public double minDot = 0.88;
    public boolean critOnly = true; // всегда true — только криты
    public boolean triggerEnabled = true;
    public int toggleKey = 82;

    public double skipFallChance = 0.0;   // не пропускаем падения
    public long fallDelayMaxMs = 10;
    public double missChance = 0.06;      // 6% миссов (взмах без удара)
    public double splashChance = 0.04;    // 4% сплешей (взмах без удара)
    public long attackIntervalMinMs = 80;
    public long attackIntervalMaxMs = 140;
    public double aimOffsetBlocks = 0.15;
    public double hitboxCenterBias = 0.5;
    public long targetSwitchMinMs = 60;
    public long targetSwitchMaxMs = 140;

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
