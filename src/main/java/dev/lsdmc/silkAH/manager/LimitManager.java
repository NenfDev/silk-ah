package dev.lsdmc.silkAH.manager;

import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

public class LimitManager {
    private final Plugin plugin;

    private final Map<String, GroupRule> groups = new HashMap<>();
    private String defaultGroup = "default";

    public LimitManager(Plugin plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        groups.clear();
        File file = new File(plugin.getDataFolder(), "limits.yml");
        if (!file.exists()) {
            plugin.saveResource("limits.yml", false);
        }
        YamlConfiguration yml = YamlConfiguration.loadConfiguration(file);
        var sec = yml.getConfigurationSection("groups");
        if (sec != null) {
            for (String key : sec.getKeys(false)) {
                int slots = sec.getInt(key + ".slots", 10);
                int duration = sec.getInt(key + ".duration_hours", 24);
                double taxPercent = sec.getDouble(key + ".tax_percent", 5.0);
                int minDur = Math.max(1, sec.getInt(key + ".min_duration_hours", 1));
                int maxDur = sec.getInt(key + ".max_duration_hours", 48);
                groups.put(key.toLowerCase(), new GroupRule(slots, duration, taxPercent, minDur, maxDur));
            }
        }
        // Ensure default
        groups.putIfAbsent("default", new GroupRule(10, 24, 5.0, 1, 48));
        defaultGroup = "default";
    }

    public int getMaxSlots(Player player) {
        return getRule(player).slots;
    }

    public int getDefaultDurationHours(Player player) {
        return getRule(player).durationHours;
    }

    /**
     * Returns the tax percent for the given seller UUID (e.g., 5.0 for 5%).
     */
    public double getTaxPercentForSeller(java.util.UUID seller) {
        Player p = plugin.getServer().getPlayer(seller);
        if (p == null) {
            return groups.get(defaultGroup).taxPercent;
        }
        return getRule(p).taxPercent;
    }

    /**
     * Backward-compatible API that returns tax rate as a fraction (e.g., 0.05 for 5%).
     */
    public double getTaxRate(Player player, dev.lsdmc.silkAH.model.Listing listing) {
        return getRule(player).taxPercent / 100.0;
    }

    public boolean canListHighValue(Player player, org.bukkit.inventory.ItemStack item) {
        // Placeholder for future rules
        return true;
    }

    private GroupRule getRule(Player player) {
        String group = resolveGroup(player);
        return groups.getOrDefault(group, groups.get(defaultGroup));
    }

    private String resolveGroup(Player player) {
        // Prefer explicit group permissions like silkah.group.vip, fallback to silkah.limit.vip
        for (String key : groups.keySet()) {
            if (player.hasPermission("silkah.group." + key) || player.hasPermission("silkah.limit." + key)) {
                return key;
            }
        }
        return defaultGroup;
    }

    public int getMinDurationHours(Player player) {
        return Math.max(1, getRule(player).minDurationHours);
    }

    public int getMaxDurationHours(Player player) {
        int max = getRule(player).maxDurationHours;
        return max <= 0 ? getRule(player).durationHours : max;
    }

    private record GroupRule(int slots, int durationHours, double taxPercent, int minDurationHours, int maxDurationHours) {}
}
