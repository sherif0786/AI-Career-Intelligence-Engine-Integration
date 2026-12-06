package com.aijobscreening.database;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * Handles database configuration loading and path resolution.
 * 
 * Features:
 * 1. Reads database path and options from 'config/db.properties'.
 * 2. Allows override via Environment Variable 'DB_PATH' or System Property '-Ddb.path=...'.
 * 3. Gracefully resolves relative paths whether the application is executed from the
 *    project root directory or inside the 'java-backend' folder.
 * 4. Constructs the JDBC connection string for SQLite.
 */
public class DatabaseConfig {

    private static final String DEFAULT_DB_FILENAME = "job_screening.db";
    private static final String CONFIG_FILENAME = "db.properties";

    private static String resolvedDbPath;
    private static Properties properties = new Properties();

    static {
        loadConfiguration();
    }

    /**
     * Loads settings from db.properties if available.
     */
    private static void loadConfiguration() {
        // Try candidate locations for db.properties
        File[] candidateConfigFiles = new File[] {
            new File("config/" + CONFIG_FILENAME),
            new File("java-backend/config/" + CONFIG_FILENAME),
            new File("../config/" + CONFIG_FILENAME)
        };

        boolean loaded = false;
        for (File file : candidateConfigFiles) {
            if (file.exists() && file.isFile()) {
                try (InputStream in = new FileInputStream(file)) {
                    properties.load(in);
                    loaded = true;
                    break;
                } catch (IOException e) {
                    System.err.println("[DatabaseConfig] Warning: Could not read " + file.getPath() + ": " + e.getMessage());
                }
            }
        }

        if (!loaded) {
            // Also attempt loading from classpath as fallback
            try (InputStream in = DatabaseConfig.class.getClassLoader().getResourceAsStream(CONFIG_FILENAME)) {
                if (in != null) {
                    properties.load(in);
                }
            } catch (IOException ignored) {
            }
        }

        // Determine the database file path
        resolveDatabasePath();
    }

    /**
     * Resolves the actual database file location on disk.
     */
    private static void resolveDatabasePath() {
        // 1. Check System Property first
        String configuredPath = System.getProperty("db.path");

        // 2. Check Environment Variable
        if (configuredPath == null || configuredPath.trim().isEmpty()) {
            configuredPath = System.getenv("DB_PATH");
        }

        // 3. Check property file
        if (configuredPath == null || configuredPath.trim().isEmpty()) {
            configuredPath = properties.getProperty("db.path", DEFAULT_DB_FILENAME);
        }

        // Try locating the file relative to different execution roots
        File targetFile = new File(configuredPath);
        if (!targetFile.exists()) {
            File[] fallbacks = new File[] {
                new File(DEFAULT_DB_FILENAME),
                new File("../" + DEFAULT_DB_FILENAME),
                new File("d:/Chrome Downloads/AI-Career-Intelligence-java/" + DEFAULT_DB_FILENAME)
            };

            for (File fb : fallbacks) {
                if (fb.exists() && fb.isFile()) {
                    targetFile = fb;
                    break;
                }
            }
        }

        try {
            resolvedDbPath = targetFile.getCanonicalPath();
        } catch (IOException e) {
            resolvedDbPath = targetFile.getAbsolutePath();
        }
    }

    /**
     * Returns the absolute, canonical file path to the SQLite database.
     */
    public static String getDatabasePath() {
        if (resolvedDbPath == null) {
            resolveDatabasePath();
        }
        return resolvedDbPath;
    }

    /**
     * Returns the JDBC URL for SQLite (e.g., jdbc:sqlite:C:/path/to/job_screening.db).
     */
    public static String getJdbcUrl() {
        return "jdbc:sqlite:" + getDatabasePath().replace('\\', '/');
    }

    /**
     * Returns whether the database file exists on disk.
     */
    public static boolean databaseExists() {
        return new File(getDatabasePath()).exists();
    }
}
