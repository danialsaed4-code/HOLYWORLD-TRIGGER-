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
    public double minDot = 0.985;
    public boolean critOnly = true;
    public boolean triggerEnabled = true;
    public int toggleKey = 82;

    // Бить только при зажатой ЛКМ
    public boolean requireAttackKey = true;

    // Чистые криты — без миссов, сплешей, пауз, обычных ударов.
    public long fallDelayMaxMs = 0;
    public double missChance = 0.0;
    public double splashChance = 0.0;
    public long attackIntervalMinMs = 0;
    public long attackIntervalMaxMs = 0;

    public double aimOffsetBlocks = 0.0;
    public double hitboxCenterBias = 0.5;
    public long targetSwitchMinMs = 0;
    public long targetSwitchMaxMs = 0;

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
