package dev.lsdmc.silkAH.model;

import org.bukkit.Material;

/**
 * A single watch rule with optional filters.
 */
public class WatchEntry {
    private final Material key;           // optional exact material (nullable)
    private final Double minPrice;
    private final Double maxPrice;
    private final String nameQuery;       // substring on display name
    private final String loreQuery;       // substring on any lore line
    private final String enchantQuery;    // substring on enchantment keys
    private final String seller;          // player name or UUID substring

    public WatchEntry(Material key, Double minPrice, Double maxPrice) {
        this(key, minPrice, maxPrice, null, null, null, null);
    }

    public WatchEntry(Material key, Double minPrice, Double maxPrice, String nameQuery, String loreQuery, String enchantQuery, String seller) {
        this.key = key;
        this.minPrice = minPrice;
        this.maxPrice = maxPrice;
        this.nameQuery = emptyToNull(nameQuery);
        this.loreQuery = emptyToNull(loreQuery);
        this.enchantQuery = emptyToNull(enchantQuery);
        this.seller = emptyToNull(seller);
    }

    private String emptyToNull(String s) { return (s == null || s.isBlank()) ? null : s; }

    public Material getKey() { return key; }
    public Double getMinPrice() { return minPrice; }
    public Double getMaxPrice() { return maxPrice; }
    public String getNameQuery() { return nameQuery; }
    public String getLoreQuery() { return loreQuery; }
    public String getEnchantQuery() { return enchantQuery; }
    public String getSeller() { return seller; }

    public boolean matches(Listing listing) {
        if (listing == null) return false;
        if (listing.getItem() == null) return false;
        if (key != null && listing.getItem().getType() != key) return false;
        double price = listing.getPrice();
        if (minPrice != null && price < minPrice) return false;
        if (maxPrice != null && price > maxPrice) return false;

        var meta = listing.getItem().getItemMeta();
        java.util.Locale L = java.util.Locale.ROOT;
        if (nameQuery != null) {
            String display = "";
            if (meta != null && meta.hasDisplayName()) {
                try {
                    display = net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText().serialize(meta.displayName());
                } catch (Throwable ignored) {}
            }
            String pretty = listing.getItem().getType().name().replace('_', ' ');
            if (!(display.toLowerCase(L).contains(nameQuery.toLowerCase(L)) || pretty.toLowerCase(L).contains(nameQuery.toLowerCase(L)))) return false;
        }
        if (loreQuery != null) {
            boolean ok = false;
            if (meta != null && meta.lore() != null) {
                for (net.kyori.adventure.text.Component c : meta.lore()) {
                    try {
                        String plain = net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText().serialize(c);
                        if (plain != null && plain.toLowerCase(L).contains(loreQuery.toLowerCase(L))) { ok = true; break; }
                    } catch (Throwable ignored) {}
                }
            }
            if (!ok) return false;
        }
        if (enchantQuery != null) {
            if (meta == null || meta.getEnchants() == null || meta.getEnchants().isEmpty()) return false;
            String q = enchantQuery.toLowerCase(L).replace(" ", "_");
            boolean ok = false;
            for (var e : meta.getEnchants().keySet()) {
                String key = e.getKey().getKey().toLowerCase(L);
                String ns = e.getKey().getNamespace().toLowerCase(L);
                if (key.contains(q) || (ns + ":" + key).contains(q)) { ok = true; break; }
            }
            if (!ok) return false;
        }
        if (seller != null) {
            String name = org.bukkit.Bukkit.getOfflinePlayer(listing.getSeller()).getName();
            String idStr = listing.getSeller().toString();
            String s = seller.toLowerCase(L);
            if (!((name != null && name.toLowerCase(L).contains(s)) || idStr.toLowerCase(L).startsWith(s))) return false;
        }

        return true;
    }
}
