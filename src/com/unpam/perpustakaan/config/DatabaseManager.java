package com.unpam.perpustakaan.config;

import java.io.FileInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;

/**
 * Mengelola koneksi JDBC ke database MySQL dan inisialisasi skema awal.
 */
public final class DatabaseManager {
    private static String host = "127.0.0.1";
    private static String port = "3306";
    private static String dbName = "perpustakaan_unpam";
    private static String user = "root";
    private static String password = "";
    private static boolean initialized = false;

    static {
        loadProperties();
    }

    private DatabaseManager() {
    }

    private static void loadProperties() {
        Path propPath = Path.of("config", "db.properties");
        if (!Files.exists(propPath)) {
            return;
        }
        Properties props = new Properties();
        try (FileInputStream fis = new FileInputStream(propPath.toFile())) {
            props.load(fis);
            host = props.getProperty("db.host", host).trim();
            port = props.getProperty("db.port", port).trim();
            dbName = props.getProperty("db.name", dbName).trim();
            user = props.getProperty("db.user", user).trim();
            password = props.getProperty("db.password", password);
        } catch (IOException e) {
            System.err.println("Gagal membaca config/db.properties, menggunakan konfigurasi default: " + e.getMessage());
        }
    }

    public static String getConnectionSummary() {
        return user + "@" + host + ":" + port + "/" + dbName;
    }

    public static Connection getConnection() throws SQLException {
        String url = String.format(
                "jdbc:mysql://%s:%s/%s?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Jakarta",
                host, port, dbName);
        return DriverManager.getConnection(url, user, password);
    }

    /**
     * Memastikan database dan tabel tersedia dengan menjalankan db/schema.sql bila diperlukan.
     */
    public static synchronized void ensureDatabaseInitialized() throws SQLException {
        if (initialized) {
            return;
        }
        String rootUrl = String.format(
                "jdbc:mysql://%s:%s/?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Jakarta&allowMultiQueries=true",
                host, port);
        Path schemaPath = Path.of("db", "schema.sql");
        if (Files.exists(schemaPath)) {
            try {
                String sql = Files.readString(schemaPath, StandardCharsets.UTF_8);
                try (Connection conn = DriverManager.getConnection(rootUrl, user, password);
                     Statement stmt = conn.createStatement()) {
                    for (String block : sql.split(";\\s*\\r?\\n")) {
                        String trimmed = block.trim();
                        if (!trimmed.isEmpty() && !trimmed.startsWith("--")) {
                            stmt.execute(trimmed);
                        }
                    }
                }
            } catch (IOException e) {
                throw new SQLException("Gagal membaca db/schema.sql: " + e.getMessage(), e);
            }
        }
        initialized = true;
    }

    public static boolean testConnection() {
        try (Connection conn = getConnection()) {
            return conn != null && !conn.isClosed();
        } catch (SQLException e) {
            return false;
        }
    }
}
