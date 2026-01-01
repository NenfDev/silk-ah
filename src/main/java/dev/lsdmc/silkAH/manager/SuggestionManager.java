package dev.lsdmc.silkAH.manager;

import dev.lsdmc.silkAH.SilkAH;
import org.bukkit.Bukkit;
import org.bukkit.Material;

import java.util.*;

public class SuggestionManager {
    private final SilkAH plugin;
    private final List<Provider> providers = new ArrayList<>();

    public SuggestionManager(SilkAH plugin) {
        this.plugin = plugin;
        // Register default providers
        providers.add(new ActiveListingsProvider());
        providers.add(new OnlineInventoriesProvider());
    }

    public List<Material> topSuggestions(int limit) {
        Map<Material, Integer> counts = new HashMap<>();
        for (Provider p : providers) {
            try {
                Map<Material, Integer> c = p.scan();
                if (c != null) {
                    for (var e : c.entrySet()) counts.merge(e.getKey(), e.getValue(), Integer::sum);
                }
            } catch (Throwable ignored) {}
        }
        return counts.entrySet().stream()
                .sorted((a,b) -> Integer.compare(b.getValue(), a.getValue()))
                .limit(limit)
                .map(Map.Entry::getKey)
                .toList();
    }

    public interface Provider {
        Map<Material, Integer> scan();
    }

    private class ActiveListingsProvider implements Provider {
        @Override public Map<Material, Integer> scan() {
            Map<Material, Integer> c = new HashMap<>();
            for (var l : plugin.getListingManager().getActiveListings()) {
                Material m = l.getItem() == null ? null : l.getItem().getType();
                if (m == null || m == Material.AIR) continue;
                c.merge(m, 1, Integer::sum);
            }
            return c;
        }
    }

    private class OnlineInventoriesProvider implements Provider {
        @Override public Map<Material, Integer> scan() {
            Map<Material, Integer> c = new HashMap<>();
            Bukkit.getOnlinePlayers().forEach(p -> {
                Arrays.stream(p.getInventory().getContents()).filter(Objects::nonNull).forEach(is -> c.merge(is.getType(), is.getAmount(), Integer::sum));
                Arrays.stream(p.getEnderChest().getContents()).filter(Objects::nonNull).forEach(is -> c.merge(is.getType(), is.getAmount(), Integer::sum));
            });
            return c;
        }
    }
}
