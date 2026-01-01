package dev.lsdmc.silkAH.manager;

import dev.lsdmc.silkAH.storage.Database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class SettingsManager {
    private final Database db;
    private final Map<UUID, Boolean> notifications = new ConcurrentHashMap<>();

    public SettingsManager(Database db) {
        this.db = db;
    }

    public void load(UUID p) {
        try (Connection conn = db.connect();
             PreparedStatement ps = conn.prepareStatement("SELECT notifications FROM settings WHERE player = ?")) {
            ps.setString(1, p.toString());
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                notifications.put(p, rs.getInt("notifications") == 1);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public boolean isNotificationsEnabled(UUID p) {
        return notifications.getOrDefault(p, true);
    }

    public boolean toggleNotifications(UUID p) {
        boolean next = !isNotificationsEnabled(p);
        notifications.put(p, next);
        save(p, next);
        return next;
    }

    private void save(UUID p, boolean enabled) {
        try (Connection conn = db.connect();
             PreparedStatement ps = conn.prepareStatement("INSERT INTO settings (player, notifications) VALUES (?, ?) ON CONFLICT(player) DO UPDATE SET notifications = excluded.notifications")) {
            ps.setString(1, p.toString());
            ps.setInt(2, enabled ? 1 : 0);
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}
