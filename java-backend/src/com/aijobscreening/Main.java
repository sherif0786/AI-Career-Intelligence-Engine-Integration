package com.aijobscreening;

import com.aijobscreening.controller.HealthController;
import com.sun.net.httpserver.HttpServer;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.util.Properties;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadPoolExecutor;

/**
 * Main application entry point for the Core Java AI Career Intelligence Engine REST API.
 * 
 * Features:
 * - Uses Core Java's built-in HttpServer (com.sun.net.httpserver.HttpServer) - No Spring Boot.
 * - Configurable server port (args, System property, env variable, or app.properties).
 * - Multi-threaded request execution using a thread pool.
 * - Clean request routing to controller handlers.
 * - Graceful JVM shutdown hook handling.
 */
public class Main {

    private static final int DEFAULT_PORT = 8081;
    private static final String CONFIG_FILENAME = "app.properties";

    public static void main(String[] args) {
        int port = resolvePort(args);

        try {
            // 1. Create the HTTP server bound to the configured port
            HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);

            // 2. Register REST API endpoint routes
            // Test endpoint: GET /api/test
            server.createContext("/api/test", new HealthController());

            // AI Status endpoint: GET /api/ai/status
            server.createContext("/api/ai/status", exchange -> {
                if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                    com.aijobscreening.util.HttpResponseUtil.sendEmptyResponse(exchange, 204);
                    return;
                }
                boolean configured = com.aijobscreening.ai.GeminiConfig.isConfigured();
                String masked = com.aijobscreening.ai.GeminiConfig.getMaskedKey();
                String json = "{\"status\":\"ok\",\"provider\":\"Google Gemini\",\"model\":\""
                        + com.aijobscreening.ai.GeminiConfig.getModelName() + "\",\"configured\":"
                        + configured + ",\"masked_key\":\"" + masked + "\"}";
                com.aijobscreening.util.HttpResponseUtil.sendJsonResponse(exchange, 200, json);
            });

            // AI Screening endpoints: /api/screening/*
            server.createContext("/api/screening", new com.aijobscreening.controller.ScreeningController());

            // User Authentication endpoints: /api/auth/*
            server.createContext("/api/auth", new com.aijobscreening.controller.AuthController());

            // Job Listings & Management endpoints: /api/jobs/*
            server.createContext("/api/jobs", new com.aijobscreening.controller.JobController());

            // Job Application endpoints: /api/applications/*
            server.createContext("/api/applications", new com.aijobscreening.controller.ApplicationController());

            // User Profile endpoints: /api/profile/*
            server.createContext("/api/profile", new com.aijobscreening.controller.ProfileController());

            // Career Intelligence endpoints: /api/career/*
            server.createContext("/api/career", new com.aijobscreening.controller.CareerIntelligenceController());

            // Admin Analytics & Audit endpoints: /api/admin/*
            server.createContext("/api/admin", new com.aijobscreening.controller.AdminController());

            // Static Web File Handler (Serves pure HTML/CSS/JS frontend & uploads on port 8081)
            server.createContext("/", new com.aijobscreening.controller.StaticFileHandler());

            // 3. Configure a multi-threaded executor for handling concurrent requests
            ThreadPoolExecutor threadPool = (ThreadPoolExecutor) Executors.newFixedThreadPool(10);
            server.setExecutor(threadPool);

            // 4. Attach a JVM shutdown hook for graceful server stop
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                System.out.println("\n[Server] Shutting down Core Java HTTP Server...");
                server.stop(1); // Stop accepting new requests with 1-second delay
                threadPool.shutdown();
                System.out.println("[Server] Server stopped successfully.");
            }));

            // 5. Start listening for incoming HTTP requests
            server.start();

            System.out.println("==========================================================");
            System.out.println("  Core Java REST API Server Started Successfully          ");
            System.out.println("==========================================================");
            System.out.println("  Base URL      : http://localhost:" + port);
            System.out.println("  Test Endpoint : http://localhost:" + port + "/api/test");
            System.out.println("  Listening on  : 0.0.0.0:" + port);
            System.out.println("  Status        : READY");
            System.out.println("==========================================================");
            System.out.println("  Press CTRL+C in this console to stop the server.");

        } catch (IOException e) {
            System.err.println("[Server] Failed to start HTTP server on port " + port + ": " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }

    /**
     * Resolves the server port from multiple configuration sources with fallback to 8080.
     * Order of precedence:
     * 1. Command-line argument (args[0])
     * 2. System Property (-Dserver.port=...)
     * 3. Environment Variable (SERVER_PORT or PORT)
     * 4. Configuration file (config/app.properties)
     * 5. Default port: 8080
     */
    private static int resolvePort(String[] args) {
        // 1. Command line argument
        if (args != null && args.length > 0) {
            try {
                return Integer.parseInt(args[0].trim());
            } catch (NumberFormatException ignored) {}
        }

        // 2. System property
        String sysPort = System.getProperty("server.port");
        if (sysPort != null && !sysPort.trim().isEmpty()) {
            try {
                return Integer.parseInt(sysPort.trim());
            } catch (NumberFormatException ignored) {}
        }

        // 3. Environment variables
        String envPort = System.getenv("APP_PORT");
        if (envPort == null || envPort.trim().isEmpty()) {
            envPort = System.getenv("SERVER_PORT");
        }
        if (envPort == null || envPort.trim().isEmpty()) {
            envPort = System.getenv("PORT");
        }
        if (envPort != null && !envPort.trim().isEmpty()) {
            try {
                return Integer.parseInt(envPort.trim());
            } catch (NumberFormatException ignored) {}
        }

        // 4. Configuration file (app.properties)
        Properties props = new Properties();
        File[] candidateFiles = new File[] {
            new File("config/" + CONFIG_FILENAME),
            new File("java-backend/config/" + CONFIG_FILENAME),
            new File("../config/" + CONFIG_FILENAME)
        };

        for (File file : candidateFiles) {
            if (file.exists() && file.isFile()) {
                try (InputStream in = new FileInputStream(file)) {
                    props.load(in);
                    String propPort = props.getProperty("server.port");
                    if (propPort != null && !propPort.trim().isEmpty()) {
                        return Integer.parseInt(propPort.trim());
                    }
                } catch (Exception ignored) {}
            }
        }

        // 5. Default fallback
        return DEFAULT_PORT;
    }
}
