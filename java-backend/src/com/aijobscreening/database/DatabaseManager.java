package com.aijobscreening.database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Reusable Database Connection Manager for the Core Java backend.
 * 
 * Responsibilities:
 * 1. Loads the SQLite JDBC Driver ('org.sqlite.JDBC').
 * 2. Provides active Connection instances via {@link #getConnection()}.
 * 3. Supports read-only connection retrieval via {@link #getReadOnlyConnection()}.
 * 4. Implements safe inspection utilities using try-with-resources.
 * 5. Contains no destructive or data-modifying queries.
 */
public class DatabaseManager {

    private static final String SQLITE_DRIVER = "org.sqlite.JDBC";

    static {
        try {
            // Explicitly load the SQLite JDBC driver class into the JVM
            Class.forName(SQLITE_DRIVER);
        } catch (ClassNotFoundException e) {
            System.err.println("[DatabaseManager] Error: SQLite JDBC Driver not found in classpath!");
            System.err.println("[DatabaseManager] Please ensure 'lib/sqlite-jdbc-3.45.3.0.jar' is included in your classpath.");
            e.printStackTrace();
        }
    }

    /**
     * Obtains a standard JDBC Connection to the configured SQLite database.
     * 
     * Callers must close the Connection after use, preferably using try-with-resources:
     * <pre>
     * try (Connection conn = DatabaseManager.getConnection()) {
     *     // database operations
     * }
     * </pre>
     * 
     * @return a new active {@link Connection} instance.
     * @throws SQLException if a database access error occurs.
     */
    public static Connection getConnection() throws SQLException {
        String url = DatabaseConfig.getJdbcUrl();
        return DriverManager.getConnection(url);
    }

    /**
     * Obtains a strict Read-Only JDBC Connection to ensure no mutations can occur.
     * 
     * @return a read-only {@link Connection} instance.
     * @throws SQLException if a database access error occurs.
     */
    public static Connection getReadOnlyConnection() throws SQLException {
        Connection conn = getConnection();
        try {
            conn.setReadOnly(true);
        } catch (SQLException ignored) {
            // Some drivers may handle read-only mode via URL parameters
        }
        return conn;
    }

    /**
     * Reads and returns all user-defined table names in the database using a
     * read-only SELECT query against the sqlite_master schema catalog.
     * 
     * Demonstrates safe try-with-resources pattern for Connection, PreparedStatement, and ResultSet.
     * 
     * @return List of table names found in the database.
     * @throws SQLException if querying fails.
     */
    public static List<String> getTableNames() throws SQLException {
        List<String> tables = new ArrayList<>();
        String sql = "SELECT name FROM sqlite_master WHERE type='table' AND name NOT LIKE 'sqlite_%' ORDER BY name ASC";

        // Try-with-resources guarantees that Connection, PreparedStatement, and ResultSet
        // are closed automatically in reverse order, even if an exception occurs.
        try (Connection conn = getReadOnlyConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                String tableName = rs.getString("name");
                tables.add(tableName);
            }
        }

        return tables;
    }

    /**
     * Returns the count of records in a given table using a read-only COUNT(*) query.
     * 
     * @param tableName name of the table to inspect.
     * @return total rows in the table.
     * @throws SQLException if the query fails.
     */
    public static int getRowCount(String tableName) throws SQLException {
        // Validate table name against sqlite_master to prevent SQL injection
        List<String> validTables = getTableNames();
        if (!validTables.contains(tableName)) {
            throw new IllegalArgumentException("Unknown table: " + tableName);
        }

        String sql = "SELECT COUNT(*) FROM " + tableName;
        try (Connection conn = getReadOnlyConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            if (rs.next()) {
                return rs.getInt(1);
            }
        }
        return 0;
    }
}
