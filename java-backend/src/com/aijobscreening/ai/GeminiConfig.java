package com.aijobscreening.ai;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;

/**
 * Configuration manager for Google Gemini AI integration.
 * 
 * Safely loads GEMINI_API_KEY from environment variables, system properties,
 * or local .env configuration files.
 * 
 * Security:
 * - API keys are never printed in logs or terminal output.
 * - {@link #getMaskedKey()} provides a safe masked representation (e.g. "AIzaSy...ABCD").
 */
public class GeminiConfig {

    public static final String DEFAULT_MODEL = "gemini-3.8-flash";
    private static String modelName = System.getProperty("gemini.model", System.getenv().getOrDefault("GEMINI_MODEL", DEFAULT_MODEL));

    public static String getModelName() {
        return modelName;
    }

    public static void setModelName(String name) {
        modelName = name;
    }

    public static String getApiEndpoint() {
        return "https://generativelanguage.googleapis.com/v1beta/models/" + modelName + ":generateContent";
    }

    private static String apiKey;

    static {
        loadApiKey();
    }

    /**
     * Resolves the API key with fallback order:
     * 1. System property (-Dgemini.api.key=...)
     * 2. Environment variable (GEMINI_API_KEY)
     * 3. Local .env file in project root or parent folders
     */
    private static void loadApiKey() {
        // 1. System property
        String key = System.getProperty("gemini.api.key");

        // 2. Environment variable
        if (key == null || key.trim().isEmpty()) {
            key = System.getenv("GEMINI_API_KEY");
        }

        // 3. Scan for .env files
        if (key == null || key.trim().isEmpty()) {
            File[] candidateEnvFiles = new File[] {
                new File(".env"),
                new File("../.env"),
                new File("d:/Chrome Downloads/AI-Career-Intelligence-java/.env")
            };

            for (File envFile : candidateEnvFiles) {
                if (envFile.exists() && envFile.isFile()) {
                    key = readKeyFromEnvFile(envFile);
                    if (key != null && !key.trim().isEmpty()) {
                        break;
                    }
                }
            }
        }

        if (key != null) {
            apiKey = key.trim();
        }
    }

    private static String readKeyFromEnvFile(File file) {
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.startsWith("#") || line.isEmpty()) {
                    continue;
                }
                if (line.startsWith("GEMINI_API_KEY=")) {
                    String value = line.substring("GEMINI_API_KEY=".length()).trim();
                    // Remove quotes if present
                    if ((value.startsWith("\"") && value.endsWith("\"")) || (value.startsWith("'") && value.endsWith("'"))) {
                        value = value.substring(1, value.length() - 1);
                    }
                    return value;
                }
            }
        } catch (IOException ignored) {}
        return null;
    }

    /**
     * Returns true if a valid Gemini API key is configured.
     */
    public static boolean isConfigured() {
        return apiKey != null && !apiKey.isEmpty() && !apiKey.equals("your_gemini_api_key_here");
    }

    /**
     * Returns the raw API key for making authenticated HTTP requests.
     */
    public static String getApiKey() {
        return apiKey;
    }

    /**
     * Allows dynamic overriding for testing error handling.
     */
    public static void setApiKey(String key) {
        apiKey = key;
    }

    /**
     * Reloads configuration from environment/.env.
     */
    public static void reload() {
        loadApiKey();
    }

    /**
     * Returns a safe, masked key representation for diagnostic logs.
     * Never exposes the full secret.
     */
    public static String getMaskedKey() {
        if (!isConfigured()) {
            return "[NOT CONFIGURED]";
        }
        if (apiKey.length() <= 8) {
            return "configured (short)";
        }
        return apiKey.substring(0, 6) + "..." + apiKey.substring(apiKey.length() - 4);
    }
}
