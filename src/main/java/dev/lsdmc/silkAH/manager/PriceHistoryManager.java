package dev.lsdmc.silkAH.manager;

import dev.lsdmc.silkAH.model.PriceStats;
import dev.lsdmc.silkAH.storage.Database;
import org.bukkit.Material;

import java.sql.*;
import java.util.*;

public class PriceHistoryManager {
    private final Database db;
    private final Map<Material, Deque<Double>> history = new HashMap<>();

    public PriceHistoryManager(Database db) {
        this.db = db;
        load();
    }

    private void load() {
        try (Connection conn = db.connect();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT * FROM price_history ORDER BY timestamp ASC")) {
            while (rs.next()) {
                try {
                    Material mat = Material.valueOf(rs.getString("material"));
                    double price = rs.getDouble("price");
                    int qty = rs.getInt("quantity");
                    Deque<Double> q = history.computeIfAbsent(mat, k -> new ArrayDeque<>());
                    for (int i = 0; i < qty; i++) q.addLast(price);
                    while (q.size() > 40) q.removeFirst();
                } catch (Exception ignored) {}
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public void recordSale(Material key, double price, int qty) {
        Deque<Double> q = history.computeIfAbsent(key, k -> new ArrayDeque<>());
        for (int i = 0; i < Math.max(1, qty); i++) q.addLast(price);
        while (q.size() > 40) q.removeFirst();

        try (Connection conn = db.connect();
             PreparedStatement ps = conn.prepareStatement("INSERT INTO price_history (material, price, quantity, timestamp) VALUES (?, ?, ?, ?)")) {
            ps.setString(1, key.name());
            ps.setDouble(2, price);
            ps.setInt(3, qty);
            ps.setLong(4, System.currentTimeMillis());
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public PriceStats getStats(Material key) {
        Deque<Double> q = history.get(key);
        if (q == null || q.isEmpty()) return new PriceStats(0, 0, 0, 0);
        double[] arr = q.stream().mapToDouble(Double::doubleValue).sorted().toArray();
        double median = arr[arr.length / 2];
        double low = arr[0];
        double high = arr[arr.length - 1];
        return new PriceStats(median, low, high, arr.length);
    }
}
