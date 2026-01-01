package dev.lsdmc.silkAH.integration;

import net.luckperms.api.LuckPerms;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;

public final class LuckPermsHook {
    private static LuckPerms api;

    private LuckPermsHook() {}

    public static void init(JavaPlugin plugin) {
        if (Bukkit.getPluginManager().getPlugin("LuckPerms") == null) {
            plugin.getLogger().info("LuckPerms not found.");
            return;
        }
        api = Bukkit.getServicesManager().load(LuckPerms.class);
        if (api != null) {
            plugin.getLogger().info("Hooked into LuckPerms API.");
        }
    }

    public static LuckPerms getApi() {
        return api;
    }
}
