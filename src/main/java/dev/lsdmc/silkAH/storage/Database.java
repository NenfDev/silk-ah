package dev.lsdmc.silkAH.storage;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public class Database {
    private final File file;

    public Database(File folder) {
        this.file = new File(folder, "silkah.db");
        if (!folder.exists()) folder.mkdirs();
        init();
    }

    private void init() {
        try (Connection conn = connect(); Statement stmt = conn.createStatement()) {
            stmt.execute("CREATE TABLE IF NOT EXISTS listings (id TEXT PRIMARY KEY, seller TEXT, item BLOB, price REAL, expires_at INTEGER)");
            stmt.execute("CREATE TABLE IF NOT EXISTS returns (player TEXT, item BLOB)");
            stmt.execute("CREATE TABLE IF NOT EXISTS price_history (material TEXT, price REAL, quantity INTEGER, timestamp INTEGER)");
            stmt.execute("CREATE TABLE IF NOT EXISTS reputation (player TEXT PRIMARY KEY, success INTEGER, cancelled INTEGER, expired INTEGER)");
            stmt.execute("CREATE TABLE IF NOT EXISTS watches (player TEXT, material TEXT, min REAL, max REAL, name_q TEXT, lore_q TEXT, enchant_q TEXT, seller_q TEXT)");
            stmt.execute("CREATE TABLE IF NOT EXISTS pending_payments (player TEXT, amount REAL, timestamp INTEGER)");
            stmt.execute("CREATE TABLE IF NOT EXISTS settings (player TEXT PRIMARY KEY, notifications INTEGER)");
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public Connection connect() throws SQLException {
        return DriverManager.getConnection("jdbc:sqlite:" + file.getAbsolutePath());
    }
}
