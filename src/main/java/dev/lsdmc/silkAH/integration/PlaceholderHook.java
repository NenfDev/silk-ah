package dev.lsdmc.silkAH.integration;

import dev.lsdmc.silkAH.SilkAH;
import me.clip.placeholderapi.PlaceholderAPIPlugin;
import org.bukkit.Bukkit;

public final class PlaceholderHook {
    private PlaceholderHook() {}

    public static void init(SilkAH plugin) {
        // no-op for now
    }

    public static void register(SilkAH plugin) {
        if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") instanceof PlaceholderAPIPlugin) {
            new SilkAHPlaceholders(plugin).register();
            plugin.getLogger().info("Registered SilkAH placeholders.");
        }
    }
}
