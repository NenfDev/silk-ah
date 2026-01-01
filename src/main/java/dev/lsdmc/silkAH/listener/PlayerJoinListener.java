package dev.lsdmc.silkAH.listener;

import dev.lsdmc.silkAH.SilkAH;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

public class PlayerJoinListener implements Listener {
    private final SilkAH plugin;

    public PlayerJoinListener(SilkAH plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        var uuid = event.getPlayer().getUniqueId();
        plugin.getEconomyManager().processPendingPayments(uuid);
        plugin.getSettingsManager().load(uuid);
    }
}
