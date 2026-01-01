package dev.lsdmc.silkAH.manager;

import dev.lsdmc.silkAH.storage.Database;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class ReputationManager {
    private final Database db;
    private final Map<UUID, Stats> stats = new HashMap<>();

    public ReputationManager(Database db) {
        this.db = db;
        load();
    }

    private void load() {
        try (Connection conn = db.connect();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT * FROM reputation")) {
            while (rs.next()) {
                UUID u = UUID.fromString(rs.getString("player"));
                Stats s = new Stats();
                s.successfulSales = rs.getInt("success");
                s.cancelledSales = rs.getInt("cancelled");
                s.expiredSales = rs.getInt("expired");
                stats.put(u, s);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void save(UUID player, Stats s) {
        try (Connection conn = db.connect();
             PreparedStatement ps = conn.prepareStatement("INSERT INTO reputation (player, success, cancelled, expired) VALUES (?, ?, ?, ?) ON CONFLICT(player) DO UPDATE SET success=excluded.success, cancelled=excluded.cancelled, expired=excluded.expired")) {
            ps.setString(1, player.toString());
            ps.setInt(2, s.successfulSales);
            ps.setInt(3, s.cancelledSales);
            ps.setInt(4, s.expiredSales);
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public void recordSale(UUID seller) {
        Stats s = stats.computeIfAbsent(seller, k -> new Stats());
        s.successfulSales++;
        save(seller, s);
    }

    public void recordCancelled(UUID seller) {
        Stats s = stats.computeIfAbsent(seller, k -> new Stats());
        s.cancelledSales++;
        save(seller, s);
    }

    public void recordExpired(UUID seller) {
        Stats s = stats.computeIfAbsent(seller, k -> new Stats());
        s.expiredSales++;
        save(seller, s);
    }

    public double score(UUID seller) {
        Stats s = stats.getOrDefault(seller, new Stats());
        int total = s.successfulSales + s.cancelledSales + s.expiredSales;
        if (total == 0) return 0.0;
        return (s.successfulSales - 0.5 * s.cancelledSales - 0.25 * s.expiredSales) / total;
    }

    private static class Stats {
        int successfulSales;
        int cancelledSales;
        int expiredSales;
    }
}
