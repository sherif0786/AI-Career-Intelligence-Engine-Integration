package com.aijobscreening.util;

import com.sun.net.httpserver.HttpExchange;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/**
 * Reusable utility class for standardized HTTP request and response handling
 * using Core Java's {@link com.sun.net.httpserver.HttpExchange}.
 * 
 * Features:
 * - Sends JSON responses with UTF-8 encoding and Content-Type application/json.
 * - Adds Cross-Origin Resource Sharing (CORS) headers for frontend compatibility.
 * - Reads incoming request payloads from request body input streams.
 * - Provides standardized error response formatting.
 */
public class HttpResponseUtil {

    /**
     * Sends a JSON response with the specified HTTP status code.
     * 
     * @param exchange     The active HTTP exchange object from HttpServer.
     * @param statusCode   HTTP status code (e.g. 200 OK, 400 Bad Request, 500 Server Error).
     * @param jsonResponse The raw JSON string to transmit.
     * @throws IOException If an I/O error occurs while sending headers or body.
     */
    public static void sendJsonResponse(HttpExchange exchange, int statusCode, String jsonResponse) throws IOException {
        byte[] responseBytes = jsonResponse.getBytes(StandardCharsets.UTF_8);

        // Set standard HTTP headers
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS");
        exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type, Authorization");

        // Send headers with response byte length
        exchange.sendResponseHeaders(statusCode, responseBytes.length);

        // Write the response payload using try-with-resources
        try (OutputStream outputStream = exchange.getResponseBody()) {
            outputStream.write(responseBytes);
            outputStream.flush();
        }
    }

    /**
     * Sends an empty response (useful for HTTP 204 No Content or pre-flight OPTIONS).
     * 
     * @param exchange   The active HTTP exchange object.
     * @param statusCode HTTP status code (typically 204).
     * @throws IOException If an I/O error occurs.
     */
    public static void sendEmptyResponse(HttpExchange exchange, int statusCode) throws IOException {
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS");
        exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type, Authorization");
        exchange.sendResponseHeaders(statusCode, -1);
    }

    /**
     * Sends a standardized JSON error message response: {"status":"error","message":"..."}
     * 
     * @param exchange   The active HTTP exchange.
     * @param statusCode HTTP error status (400, 404, 405, 500).
     * @param message    Human-readable description of the error.
     * @throws IOException If an I/O error occurs.
     */
    public static void sendErrorResponse(HttpExchange exchange, int statusCode, String message) throws IOException {
        String sanitized = message.replace("\"", "\\\"");
        String json = "{\"status\":\"error\",\"message\":\"" + sanitized + "\"}";
        sendJsonResponse(exchange, statusCode, json);
    }

    /**
     * Reads the entire HTTP request body into a String.
     * 
     * @param exchange The active HTTP exchange.
     * @return The request body content as a UTF-8 String, or empty string if empty.
     * @throws IOException If reading the input stream fails.
     */
    public static String readRequestBody(HttpExchange exchange) throws IOException {
        InputStream inputStream = exchange.getRequestBody();
        if (inputStream == null) {
            return "";
        }

        StringBuilder stringBuilder = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                stringBuilder.append(line).append("\n");
            }
        }
        return stringBuilder.toString().trim();
    }
}
