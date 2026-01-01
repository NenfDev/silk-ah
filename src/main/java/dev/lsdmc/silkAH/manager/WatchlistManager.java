package dev.lsdmc.silkAH.manager;

import dev.lsdmc.silkAH.SilkAH;
import dev.lsdmc.silkAH.model.Listing;
import dev.lsdmc.silkAH.model.WatchEntry;
import dev.lsdmc.silkAH.storage.Database;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.sql.*;
import java.util.*;

public class WatchlistManager {
    private final SilkAH plugin;
    private final Database db;
    private final Map<UUID, List<WatchEntry>> watches = new HashMap<>();

    public WatchlistManager(SilkAH plugin, Database db) {
        this.plugin = plugin;
        this.db = db;
        load();
    }

    private void load() {
        try (Connection conn = db.connect();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT * FROM watches")) {
            while (rs.next()) {
                UUID u = UUID.fromString(rs.getString("player"));
                String matStr = rs.getString("material");
                Material mat = matStr == null ? null : Material.valueOf(matStr);
                Double min = rs.getObject("min") != null ? rs.getDouble("min") : null;
                Double max = rs.getObject("max") != null ? rs.getDouble("max") : null;
                String nameQ = rs.getString("name_q");
                String loreQ = rs.getString("lore_q");
                String enchantQ = rs.getString("enchant_q");
                String sellerQ = rs.getString("seller_q");
                watches.computeIfAbsent(u, k -> new ArrayList<>()).add(new WatchEntry(mat, min, max, nameQ, loreQ, enchantQ, sellerQ));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void save(UUID player) {
        try (Connection conn = db.connect()) {
            try (PreparedStatement ps = conn.prepareStatement("DELETE FROM watches WHERE player = ?")) {
                ps.setString(1, player.toString());
                ps.executeUpdate();
            }
            List<WatchEntry> list = watches.get(player);
            if (list == null || list.isEmpty()) return;
            try (PreparedStatement ps = conn.prepareStatement("INSERT INTO watches (player, material, min, max, name_q, lore_q, enchant_q, seller_q) VALUES (?, ?, ?, ?, ?, ?, ?, ?)")) {
                for (WatchEntry w : list) {
                    ps.setString(1, player.toString());
                    ps.setString(2, w.getKey() == null ? null : w.getKey().name());
                    ps.setObject(3, w.getMinPrice());
                    ps.setObject(4, w.getMaxPrice());
                    ps.setString(5, w.getNameQuery());
                    ps.setString(6, w.getLoreQuery());
                    ps.setString(7, w.getEnchantQuery());
                    ps.setString(8, w.getSeller());
                    ps.addBatch();
                }
                ps.executeBatch();
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public void addWatch(Player player, Material key, Double minPrice, Double maxPrice) {
        watches.computeIfAbsent(player.getUniqueId(), u -> new ArrayList<>())
                .add(new WatchEntry(key, minPrice, maxPrice));
        save(player.getUniqueId());
    }

    /**
     * Add a fully-specified watch entry (advanced filters).
     */
    public void addWatch(Player player, WatchEntry entry) {
        watches.computeIfAbsent(player.getUniqueId(), u -> new ArrayList<>()).add(entry);
        save(player.getUniqueId());
    }

    public boolean removeWatch(Player player, Material key) {
        List<WatchEntry> list = watches.get(player.getUniqueId());
        if (list == null) return false;
        boolean removed = list.removeIf(w -> w.getKey() == key);
        if (list.isEmpty()) watches.remove(player.getUniqueId());
        save(player.getUniqueId());
        return removed;
    }

    public boolean hasWatch(Player player, Material key) {
        List<WatchEntry> list = watches.get(player.getUniqueId());
        if (list == null) return false;
        for (WatchEntry w : list) if (w.getKey() == key) return true;
        return false;
    }

    /**
     * Returns the first watch entry for the given material, if present.
     */
    public java.util.Optional<WatchEntry> getWatch(Player player, Material key) {
        List<WatchEntry> list = watches.get(player.getUniqueId());
        if (list == null) return java.util.Optional.empty();
        for (WatchEntry w : list) if (w.getKey() == key) return java.util.Optional.of(w);
        return java.util.Optional.empty();
    }

    public boolean toggle(Player player, Material key) {
        if (hasWatch(player, key)) {
            removeWatch(player, key);
            return false;
        } else {
            addWatch(player, key, null, null);
            return true;
        }
    }

    public List<WatchEntry> getWatches(Player player) {
        return Collections.unmodifiableList(watches.getOrDefault(player.getUniqueId(), List.of()));
    }

    public void clear(Player player) {
        watches.remove(player.getUniqueId());
        save(player.getUniqueId());
    }

    /**
     * Replace any existing watch for the given material with new bounds.
     */
    public void updateWatch(Player player, Material key, Double min, Double max) {
        List<WatchEntry> list = watches.computeIfAbsent(player.getUniqueId(), u -> new ArrayList<>());
        list.removeIf(w -> w.getKey() == key);
        list.add(new WatchEntry(key, min, max));
        save(player.getUniqueId());
    }

    /**
     * Replace any existing watch for the given material with a fully-specified entry.
     */
    public void updateWatch(Player player, WatchEntry entry) {
        List<WatchEntry> list = watches.computeIfAbsent(player.getUniqueId(), u -> new ArrayList<>());
        list.removeIf(w -> w.getKey() == entry.getKey());
        list.add(entry);
        save(player.getUniqueId());
    }

    public void notifyMatches(Listing listing) {
        // Global notification toggle
        if (!plugin.getConfig().getBoolean("notifications.enabled", true)) return;

        // Notify any player whose watch matches this listing
        for (Map.Entry<UUID, List<WatchEntry>> e : watches.entrySet()) {
            UUID uuid = e.getKey();
            // Per-player notification toggle
            if (!plugin.getSettingsManager().isNotificationsEnabled(uuid)) continue;

            for (WatchEntry w : e.getValue()) {
                if (w.matches(listing)) {
                    var p = plugin.getServer().getPlayer(uuid);
                    if (p != null) {
                        p.sendMessage(plugin.getMessages().msg("watch.notify", java.util.Map.of(
                                "material", listing.getItem().getType().name(),
                                "price", dev.lsdmc.silkAH.util.Text.money(listing.getPrice())
                        )));
                        if (plugin.getConfig().getBoolean("gui.sounds", true)) {
                            try { p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_BELL, 0.7f, 1.6f); } catch (Throwable ignored) {}
                        }
                    }
                }
            }
        }
    }
}
