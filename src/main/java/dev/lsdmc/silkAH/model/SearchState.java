package dev.lsdmc.silkAH.model;

import org.bukkit.Material;

/**
 * Represents current search parameters applied to the listings view.
 */
public record SearchState(
        String query,          // display name or pretty material contains
        Double minPrice,
        Double maxPrice,
        Sort sort,
        Material material,     // optional exact material filter
        String loreQuery,      // substring match against any lore line
        String enchantQuery,   // substring match against enchantment keys
        String seller          // player name or UUID (string)
) {
    public enum Sort { PRICE_ASC, PRICE_DESC, ENDING_SOON, NEWEST }
}
