package dev.lsdmc.silkAH.integration;

import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

public final class VaultHook {
    private static Economy economy;

    private VaultHook() {}

    public static void init(JavaPlugin plugin) {
        if (Bukkit.getPluginManager().getPlugin("Vault") == null) {
            plugin.getLogger().info("Vault not found, economy features disabled.");
            return;
        }
        RegisteredServiceProvider<Economy> rsp = plugin.getServer().getServicesManager().getRegistration(Economy.class);
        if (rsp != null) {
            economy = rsp.getProvider();
            plugin.getLogger().info("Hooked into Vault economy: " + economy.getName());
        } else {
            plugin.getLogger().warning("No Vault economy provider found.");
        }
    }

    public static Economy getEconomy() {
        return economy;
    }
}
