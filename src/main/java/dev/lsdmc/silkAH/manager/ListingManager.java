package dev.lsdmc.silkAH.manager;

import dev.lsdmc.silkAH.SilkAH;
import dev.lsdmc.silkAH.event.AuctionCreateEvent;
import dev.lsdmc.silkAH.event.AuctionExpireEvent;
import dev.lsdmc.silkAH.model.Listing;
import dev.lsdmc.silkAH.storage.Database;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import dev.lsdmc.silkAH.util.Text;
import net.kyori.adventure.text.Component;

import java.sql.*;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;

public class ListingManager {
    private final SilkAH plugin;
    private final Database database;
    private final List<Listing> active = new CopyOnWriteArrayList<>();
    // Pending returns for sellers whose listings expired
    private final Map<UUID, List<ItemStack>> pendingReturns = new HashMap<>();

    public ListingManager(SilkAH plugin, Database database) {
        this.plugin = plugin;
        this.database = database;
        load();
    }

    public Database getDatabase() {
        return database;
    }

    private void load() {
        try (Connection conn = database.connect();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT * FROM listings")) {
            while (rs.next()) {
                UUID id = UUID.fromString(rs.getString("id"));
                UUID seller = UUID.fromString(rs.getString("seller"));
                byte[] bytes = rs.getBytes("item");
                ItemStack item = ItemStack.deserializeBytes(bytes);
                double price = rs.getDouble("price");
                long expiresAt = rs.getLong("expires_at");
                active.add(new Listing(id, seller, item, price, expiresAt));
            }
        } catch (Exception e) {
            plugin.getLogger().severe("Failed to load listings: " + e.getMessage());
        }

        try (Connection conn = database.connect();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT * FROM returns")) {
            while (rs.next()) {
                UUID player = UUID.fromString(rs.getString("player"));
                byte[] bytes = rs.getBytes("item");
                ItemStack item = ItemStack.deserializeBytes(bytes);
                pendingReturns.computeIfAbsent(player, u -> new ArrayList<>()).add(item);
            }
        } catch (Exception e) {
            plugin.getLogger().severe("Failed to load returns: " + e.getMessage());
        }
    }

    private void saveListing(Listing l) {
        try (Connection conn = database.connect();
             PreparedStatement ps = conn.prepareStatement("INSERT INTO listings (id, seller, item, price, expires_at) VALUES (?, ?, ?, ?, ?)")) {
            ps.setString(1, l.getId().toString());
            ps.setString(2, l.getSeller().toString());
            ps.setBytes(3, l.getItem().serializeAsBytes());
            ps.setDouble(4, l.getPrice());
            ps.setLong(5, l.getExpiresAt());
            ps.executeUpdate();
        } catch (SQLException e) {
            plugin.getLogger().severe("Failed to save listing " + l.getId() + ": " + e.getMessage());
        }
    }

    private void deleteListing(UUID id) {
        try (Connection conn = database.connect();
             PreparedStatement ps = conn.prepareStatement("DELETE FROM listings WHERE id = ?")) {
            ps.setString(1, id.toString());
            ps.executeUpdate();
        } catch (SQLException e) {
            plugin.getLogger().severe("Failed to delete listing " + id + ": " + e.getMessage());
        }
    }

    private void addReturn(UUID player, ItemStack item) {
        try (Connection conn = database.connect();
             PreparedStatement ps = conn.prepareStatement("INSERT INTO returns (player, item) VALUES (?, ?)")) {
            ps.setString(1, player.toString());
            ps.setBytes(2, item.serializeAsBytes());
            ps.executeUpdate();
        } catch (SQLException e) {
            plugin.getLogger().severe("Failed to add return for " + player + ": " + e.getMessage());
        }
    }

    private void clearReturns(UUID player) {
        try (Connection conn = database.connect();
             PreparedStatement ps = conn.prepareStatement("DELETE FROM returns WHERE player = ?")) {
            ps.setString(1, player.toString());
            ps.executeUpdate();
        } catch (SQLException e) {
            plugin.getLogger().severe("Failed to clear returns for " + player + ": " + e.getMessage());
        }
    }

    public void listItem(Player seller, ItemStack item, double price, long durationMillis) {
        // Enforce max active listings per seller
        int maxSlots = plugin.getLimitManager().getMaxSlots(seller);
        if (countActiveBySeller(seller.getUniqueId()) >= maxSlots) {
            plugin.getMessages().sendPrefixed(seller, "listing-limit", java.util.Map.of("max", String.valueOf(maxSlots)));
            return;
        }

        // Use default duration if invalid and clamp to group bounds
        int minH = plugin.getLimitManager().getMinDurationHours(seller);
        int maxH = plugin.getLimitManager().getMaxDurationHours(seller);
        int hoursArg;
        if (durationMillis <= 0) {
            hoursArg = plugin.getLimitManager().getDefaultDurationHours(seller);
        } else {
            hoursArg = (int) Math.max(1, Math.round(durationMillis / 3600000.0));
        }
        int hours = Math.max(minH, Math.min(maxH, hoursArg));
        durationMillis = hours * 60L * 60L * 1000L;
        UUID id = UUID.randomUUID();
        long expiresAt = System.currentTimeMillis() + Math.max(0, durationMillis);
        Listing listing = new Listing(id, seller.getUniqueId(), item.clone(), price, expiresAt);
        active.add(listing);
        saveListing(listing);
        Bukkit.getPluginManager().callEvent(new AuctionCreateEvent(listing));
        // Notify watchlist matches
        plugin.getWatchlistManager().notifyMatches(listing);

        // Subtle feedback to the lister (action bar + gentle sound)
        int hoursMsg = (int) Math.max(1, Math.round(durationMillis / 3600000.0));
        seller.sendActionBar(plugin.getMessages().msg("listed-actionbar", java.util.Map.of(
                "price", Text.money(price),
                "hours", String.valueOf(hoursMsg)
        )));
        if (plugin.getConfig().getBoolean("gui.sounds", true)) {
            try { seller.playSound(seller.getLocation(), Sound.BLOCK_NOTE_BLOCK_BELL, 0.6f, 1.4f); } catch (Throwable ignored) {}
        }
    }

    public Optional<Listing> buyListing(Player buyer, UUID listingId) {
        // Early economy availability guard
        if (!plugin.getEconomyManager().isAvailable()) {
            buyer.sendMessage(plugin.getMessages().msg("economy-unavailable"));
            return Optional.empty();
        }
        Listing listing = getById(listingId).orElse(null);
        if (listing == null) return Optional.empty();
        // Basic validations
        if (listing.getSeller().equals(buyer.getUniqueId())) {
            buyer.sendMessage(plugin.getMessages().msg("cannot-buy-own"));
            return Optional.empty();
        }
        long now = System.currentTimeMillis();
        if (listing.getExpiresAt() > 0 && listing.getExpiresAt() <= now) {
            // Expired, sweep it and fail
            expireListing(listing);
            buyer.sendMessage(plugin.getMessages().msg("expired"));
            return Optional.empty();
        }

        // Attempt to withdraw funds first
        double price = listing.getPrice();
        if (!plugin.getEconomyManager().has(buyer, price)) {
            double bal = plugin.getEconomyManager().getBalance(buyer);
            java.util.Map<String, String> ph = java.util.Map.of(
                    "price", Text.money(price),
                    "balance", Text.money(bal)
            );
            buyer.sendMessage(plugin.getMessages().msg("insufficient-funds", ph));
            return Optional.empty();
        }

        // Remove from active atomically (best effort on main thread)
        boolean removed = active.remove(listing);
        if (!removed) {
            buyer.sendMessage(plugin.getMessages().msg("already-sold"));
            return Optional.empty();
        }
        deleteListing(listing.getId());

        // Process economy: withdraw buyer, deposit seller (no tax)
        boolean withdrew = plugin.getEconomyManager().withdraw(buyer, price);
        if (!withdrew) {
            // restore listing
            active.add(listing);
            saveListing(listing);
            buyer.sendMessage(plugin.getMessages().msg("payment-failed"));
            return Optional.empty();
        }
        boolean sellerPaid = plugin.getEconomyManager().deposit(Bukkit.getOfflinePlayer(listing.getSeller()), price);
        if (!sellerPaid) {
            // Attempt to compensate by refunding buyer and restoring listing
            plugin.getLogger().warning("Failed to deposit to seller for listing " + listing.getId() + ", refunding buyer and restoring listing.");
            boolean refunded = plugin.getEconomyManager().deposit(buyer, price);
            if (!refunded) {
                plugin.getLogger().severe("Refund to buyer failed after seller deposit failure for listing " + listing.getId() + ". Manual intervention required.");
            }
            // put listing back for sale
            active.add(listing);
            saveListing(listing);
            buyer.sendMessage(plugin.getMessages().msg("payment-economy-error", java.util.Map.of(
                    "refund_status", refunded ? "" : "not"
            )));
            return Optional.empty();
        }

        // Give item to buyer (drop leftovers)
        ItemStack toGive = listing.getItem().clone();
        PlayerInventory inv = buyer.getInventory();
        Map<Integer, ItemStack> leftover = inv.addItem(toGive);
        if (!leftover.isEmpty()) {
            leftover.values().forEach(is -> buyer.getWorld().dropItemNaturally(buyer.getLocation(), is));
        }

        // Fire event and update stats/history
        Bukkit.getPluginManager().callEvent(new dev.lsdmc.silkAH.event.AuctionBuyEvent(listing, buyer.getUniqueId()));
        plugin.getPriceHistoryManager().recordSale(listing.getItem().getType(), listing.getPrice(), Math.max(1, listing.getItem().getAmount()));
        plugin.getReputationManager().recordSale(listing.getSeller());

        // Buyer feedback
        java.util.Map<String, String> ph = java.util.Map.of("amount", Text.money(price));
        buyer.sendMessage(plugin.getMessages().msg("purchase-complete", ph));
        try { buyer.sendActionBar(plugin.getMessages().msg("purchase-buyer-actionbar", ph)); } catch (Throwable ignored) {}
        if (plugin.getConfig().getBoolean("gui.sounds", true)) {
            try { buyer.playSound(buyer.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.8f, 1.2f); } catch (Throwable ignored) {}
        }

        // Seller feedback if online
        Player sellerOnline = plugin.getServer().getPlayer(listing.getSeller());
        if (sellerOnline != null) {
            boolean globalNotif = plugin.getConfig().getBoolean("notifications.enabled", true);
            boolean playerNotif = plugin.getSettingsManager().isNotificationsEnabled(sellerOnline.getUniqueId());

            if (globalNotif && playerNotif) {
                String buyerName = Bukkit.getOfflinePlayer(buyer.getUniqueId()).getName();
                if (buyerName == null || buyerName.isBlank()) buyerName = buyer.getUniqueId().toString();
                java.util.Map<String, String> sph = new java.util.HashMap<>();
                sph.put("amount", Text.money(price));
                sph.put("buyer", buyerName);
                sellerOnline.sendMessage(plugin.getMessages().msg("sold-seller", sph));
                try { sellerOnline.sendActionBar(plugin.getMessages().msg("purchase-seller-actionbar", sph)); } catch (Throwable ignored) {}
                if (plugin.getConfig().getBoolean("gui.sounds", true)) {
                    try { sellerOnline.playSound(sellerOnline.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.8f, 1.0f); } catch (Throwable ignored) {}
                }
            }
        }
        return Optional.of(listing);
    }

    public List<Listing> getActiveListings() {
        return new ArrayList<>(active);
    }

    public Optional<Listing> getById(UUID id) {
        for (Listing l : active) if (l.getId().equals(id)) return Optional.of(l);
        return Optional.empty();
    }

    public int countActiveBySeller(UUID seller) {
        int c = 0;
        for (Listing l : active) if (l.getSeller().equals(seller)) c++;
        return c;
    }

    public void expireListing(Listing listing) {
        active.remove(listing);
        deleteListing(listing.getId());
        Bukkit.getPluginManager().callEvent(new AuctionExpireEvent(listing));
        // Queue return for seller
        pendingReturns.computeIfAbsent(listing.getSeller(), u -> new ArrayList<>())
                .add(listing.getItem().clone());
        addReturn(listing.getSeller(), listing.getItem());
        // Notify online seller
        var seller = plugin.getServer().getPlayer(listing.getSeller());
        if (seller != null) {
            boolean globalNotif = plugin.getConfig().getBoolean("notifications.enabled", true);
            boolean playerNotif = plugin.getSettingsManager().isNotificationsEnabled(seller.getUniqueId());
            if (globalNotif && playerNotif) {
                seller.sendMessage(plugin.getMessages().msg("listing-expired-seller"));
            }
        }
    }

    public void relist(Player seller, UUID expiredId, double newPrice) {
        // Find the listing in active cache
        Optional<Listing> opt = getById(expiredId);
        if (opt.isEmpty()) {
            seller.sendMessage(plugin.getMessages().msg("relist.not-found"));
            return;
        }

        Listing old = opt.get();
        if (!old.getSeller().equals(seller.getUniqueId())) {
            seller.sendMessage(plugin.getMessages().msg("relist.not-owner"));
            return;
        }

        // Remove old listing and create a fresh one with updated price/expiry
        active.remove(old);
        deleteListing(old.getId());

        double price = newPrice > 0 ? newPrice : old.getPrice();
        int hours = Math.max(1, plugin.getConfig().getInt("listing.default-duration-hours", 24));
        long durationMs = hours * 60L * 60L * 1000L;
        long expiresAt = System.currentTimeMillis() + durationMs;

        Listing refreshed = new Listing(UUID.randomUUID(), old.getSeller(), old.getItem().clone(), price, expiresAt);
        active.add(refreshed);
        saveListing(refreshed);

        // Treat relist as a fresh creation for events/notifications
        Bukkit.getPluginManager().callEvent(new AuctionCreateEvent(refreshed));
        plugin.getWatchlistManager().notifyMatches(refreshed);

        seller.sendMessage(plugin.getMessages().msg("relisted", java.util.Map.of(
                "price", Text.money(price),
                "hours", String.valueOf(hours)
        )));
    }

    public void sweepExpired() {
        long now = System.currentTimeMillis();
        for (Listing l : active) {
            if (l.getExpiresAt() > 0 && l.getExpiresAt() <= now) {
                expireListing(l);
            }
        }
    }

    public void shutdown() {
        // Flush caches or save state if needed
    }

    // --- Cancel (remove) listing API ---
    public enum CancelResult { SUCCESS, NOT_FOUND, NOT_OWNER }

    /**
     * Allows a seller to cancel their own active listing. The item is moved to Returns.
     */
    public CancelResult cancelListing(org.bukkit.entity.Player seller, UUID listingId) {
        Optional<Listing> opt = getById(listingId);
        if (opt.isEmpty()) return CancelResult.NOT_FOUND;
        Listing listing = opt.get();
        if (!listing.getSeller().equals(seller.getUniqueId())) return CancelResult.NOT_OWNER;

        // Remove from active; if removal fails it likely sold/expired in between
        boolean removed = active.remove(listing);
        if (!removed) return CancelResult.NOT_FOUND;
        deleteListing(listing.getId());

        // Queue return of the item to the seller
        pendingReturns.computeIfAbsent(listing.getSeller(), u -> new ArrayList<>())
                .add(listing.getItem().clone());
        addReturn(listing.getSeller(), listing.getItem());

        // Reputation bookkeeping
        try { plugin.getReputationManager().recordCancelled(listing.getSeller()); } catch (Throwable ignored) {}

        return CancelResult.SUCCESS;
    }

    /**
     * Allows an admin to force cancel any active listing.
     */
    public boolean cancelListingAdmin(Player admin, UUID id) {
        Optional<Listing> opt = getById(id);
        if (opt.isEmpty()) return false;
        Listing l = opt.get();
        active.remove(l);
        deleteListing(id);
        pendingReturns.computeIfAbsent(l.getSeller(), u -> new ArrayList<>()).add(l.getItem().clone());
        addReturn(l.getSeller(), l.getItem());
        plugin.getLogger().info("Admin " + admin.getName() + " cancelled listing " + id + " of " + l.getSeller());
        return true;
    }

    public int getPendingReturnsCount(UUID seller) {
        return pendingReturns.getOrDefault(seller, List.of()).size();
    }

    /**
     * Claims all pending returned items for the given player.
     * Returns the number of item stacks delivered.
     */
    public int claimReturns(Player player) {
        List<ItemStack> list = pendingReturns.remove(player.getUniqueId());
        if (list == null || list.isEmpty()) return 0;
        clearReturns(player.getUniqueId());
        int delivered = 0;
        for (ItemStack stack : list) {
            Map<Integer, ItemStack> leftover = player.getInventory().addItem(stack);
            if (!leftover.isEmpty()) {
                leftover.values().forEach(is -> player.getWorld().dropItemNaturally(player.getLocation(), is));
            }
            delivered++;
        }
        return delivered;
    }
}
