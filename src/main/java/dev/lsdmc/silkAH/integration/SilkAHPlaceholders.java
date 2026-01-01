package dev.lsdmc.silkAH.integration;

import dev.lsdmc.silkAH.SilkAH;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.NotNull;

public class SilkAHPlaceholders extends PlaceholderExpansion {
    private final SilkAH plugin;

    public SilkAHPlaceholders(SilkAH plugin) {
        this.plugin = plugin;
    }

    @Override
    public @NotNull String getIdentifier() {
        return "silkah";
    }

    @Override
    public @NotNull String getAuthor() {
        return String.join(", ", plugin.getDescription().getAuthors());
    }

    @Override
    public @NotNull String getVersion() {
        return plugin.getDescription().getVersion();
    }

    @Override
    public String onRequest(OfflinePlayer player, @NotNull String params) {
        // simple example: %silkah_listings_count%
        if (params.equalsIgnoreCase("listings_count")) {
            return String.valueOf(plugin.getListingManager().getActiveListings().size());
        }
        return null;
    }
}
