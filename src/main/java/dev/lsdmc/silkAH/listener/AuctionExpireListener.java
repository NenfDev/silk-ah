package dev.lsdmc.silkAH.listener;

import dev.lsdmc.silkAH.SilkAH;
import org.bukkit.event.Listener;

public class AuctionExpireListener implements Listener {
    private final SilkAH plugin;

    public AuctionExpireListener(SilkAH plugin) {
        this.plugin = plugin;
        int interval = plugin.getConfig().getInt("listing.sweep-interval-seconds", 60);
        // Run a simple sweep task
        plugin.getServer().getScheduler().runTaskTimer(plugin, () -> {
            if (plugin.getListingManager() != null) {
                plugin.getListingManager().sweepExpired();
            }
        }, 20L * 10, 20L * interval);
    }
}
