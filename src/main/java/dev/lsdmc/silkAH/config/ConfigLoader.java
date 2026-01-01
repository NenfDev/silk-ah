package dev.lsdmc.silkAH.config;

import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;

public final class ConfigLoader {

    private ConfigLoader() {}

    public static void load(JavaPlugin plugin) {
        // Ensure default config files exist
        saveIfMissing(plugin, "categories.yml");
        saveIfMissing(plugin, "limits.yml");
        saveIfMissing(plugin, "messages.yml");
        // Potentially read and cache here in future
    }

    private static void saveIfMissing(JavaPlugin plugin, String name) {
        File f = new File(plugin.getDataFolder(), name);
        if (!f.exists()) {
            plugin.saveResource(name, false);
        }
    }
}
