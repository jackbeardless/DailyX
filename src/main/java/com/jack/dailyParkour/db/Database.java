package com.jack.dailyParkour.db;

import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public class Database {
    private final String jdbcUrl;

    public Database(JavaPlugin plugin) {
        File dbFile = new File(plugin.getDataFolder(), "dailyparkour.db");
        this.jdbcUrl = "jdbc:sqlite:" + dbFile.getAbsolutePath();
    }

    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection(jdbcUrl);
    }

    public void init() throws SQLException {
        try (Connection c = getConnection(); Statement st = c.createStatement()) {
            st.executeUpdate(Tables.SQL_ASSIGNMENTS);
            st.executeUpdate(Tables.SQL_COMPLETIONS);
        }
    }
}
