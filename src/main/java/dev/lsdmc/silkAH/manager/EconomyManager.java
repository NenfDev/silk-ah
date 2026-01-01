package dev.lsdmc.silkAH.manager;

import dev.lsdmc.silkAH.SilkAH;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;

import java.sql.*;
import java.util.UUID;

public class EconomyManager {
    private final SilkAH plugin;
    private final Economy economy;

    public EconomyManager(SilkAH plugin, Economy economy) {
        this.plugin = plugin;
        this.economy = economy;
    }

    /**
     * Returns true if an economy provider is available via Vault.
     */
    public boolean isAvailable() {
        return economy != null;
    }

    /**
     * Deposit money into a player's balance. If it fails, queues it for later.
     */
    public boolean deposit(OfflinePlayer player, double amount) {
        if (economy == null) return false;
        boolean success = economy.depositPlayer(player, amount).transactionSuccess();
        if (!success) {
            queuePendingPayment(player.getUniqueId(), amount);
            return true; // Consider it 'handled' since it's queued
        }
        return true;
    }

    /**
     * Withdraw money from a player's balance.
     */
    public boolean withdraw(OfflinePlayer player, double amount) {
        if (economy == null) return false;
        return economy.withdrawPlayer(player, amount).transactionSuccess();
    }

    /**
     * Check whether the player has at least the given amount.
     */
    public boolean has(OfflinePlayer player, double amount) {
        if (economy == null) return false;
        return economy.has(player, amount);
    }

    /**
     * Get the player's current balance.
     */
    public double getBalance(OfflinePlayer player) {
        if (economy == null) return 0.0D;
        return economy.getBalance(player);
    }

    private void queuePendingPayment(UUID player, double amount) {
        try (Connection conn = plugin.getListingManager().getDatabase().connect();
             PreparedStatement ps = conn.prepareStatement("INSERT INTO pending_payments (player, amount, timestamp) VALUES (?, ?, ?)")) {
            ps.setString(1, player.toString());
            ps.setDouble(2, amount);
            ps.setLong(3, System.currentTimeMillis());
            ps.executeUpdate();
            plugin.getLogger().warning("Queued offline payment of $" + amount + " for " + player);
        } catch (SQLException e) {
            plugin.getLogger().severe("CRITICAL: Failed to queue pending payment for " + player + ": " + e.getMessage());
        }
    }

    /**
     * Checks for and processes any pending payments for the joining player.
     */
    public void processPendingPayments(UUID player) {
        if (economy == null) return;
        try (Connection conn = plugin.getListingManager().getDatabase().connect()) {
            double total = 0;
            try (PreparedStatement ps = conn.prepareStatement("SELECT SUM(amount) as total FROM pending_payments WHERE player = ?")) {
                ps.setString(1, player.toString());
                ResultSet rs = ps.executeQuery();
                if (rs.next()) total = rs.getDouble("total");
            }
            if (total <= 0) return;

            if (economy.depositPlayer(Bukkit.getOfflinePlayer(player), total).transactionSuccess()) {
                try (PreparedStatement ps = conn.prepareStatement("DELETE FROM pending_payments WHERE player = ?")) {
                    ps.setString(1, player.toString());
                    ps.executeUpdate();
                }
                plugin.getLogger().info("Processed pending payments total $" + total + " for " + player);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}
