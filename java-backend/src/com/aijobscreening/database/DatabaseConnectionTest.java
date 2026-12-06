package com.aijobscreening.database;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.SQLException;
import java.util.List;

/**
 * Read-Only Database Connection Test.
 * 
 * Verifies:
 * 1. Database file path resolution via {@link DatabaseConfig}.
 * 2. SQLite JDBC Driver loading ('org.sqlite.JDBC').
 * 3. Successful read-only connection establishment.
 * 4. Reading schema table names without modifying any records.
 * 5. Reading existing table row counts.
 */
public class DatabaseConnectionTest {

    public static void main(String[] args) {
        System.out.println("=================================================");
        System.out.println("  Core Java SQLite JDBC Read-Only Connection Test ");
        System.out.println("=================================================");

        // 1. Verify Configuration & Path
        String dbPath = DatabaseConfig.getDatabasePath();
        String jdbcUrl = DatabaseConfig.getJdbcUrl();
        boolean exists = DatabaseConfig.databaseExists();

        System.out.println("[Config] Resolved Database Path : " + dbPath);
        System.out.println("[Config] JDBC Connection URL    : " + jdbcUrl);
        System.out.println("[Config] Database File Exists   : " + (exists ? "YES (Found)" : "NO (Missing!)"));

        if (!exists) {
            System.err.println("[ERROR] Database file not found at: " + dbPath);
            System.exit(1);
        }

        // 2. Test Connection & Retrieve Metadata
        System.out.println("\n[Test] Connecting to SQLite via JDBC...");
        try (Connection conn = DatabaseManager.getReadOnlyConnection()) {
            DatabaseMetaData meta = conn.getMetaData();
            System.out.println("[Test] Connection Successful!");
            System.out.println("[Meta] Driver Name     : " + meta.getDriverName());
            System.out.println("[Meta] Driver Version  : " + meta.getDriverVersion());
            System.out.println("[Meta] Database Product: " + meta.getDatabaseProductName() + " v" + meta.getDatabaseProductVersion());

            // 3. Inspect Tables (Read-Only)
            System.out.println("\n[Test] Fetching user tables from sqlite_master catalog...");
            List<String> tables = DatabaseManager.getTableNames();
            System.out.println("[Result] Discovered " + tables.size() + " tables in database:");

            for (String table : tables) {
                int rowCount = DatabaseManager.getRowCount(table);
                System.out.println("  - Table: [" + table + "] -> Current row count: " + rowCount);
            }

            System.out.println("\n=================================================");
            System.out.println("  TEST STATUS: PASSED (100% Read-Only Inspection)");
            System.out.println("  No records were inserted, updated, or deleted.");
            System.out.println("=================================================");

        } catch (SQLException e) {
            System.err.println("\n[ERROR] Database connection test failed: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }
}
