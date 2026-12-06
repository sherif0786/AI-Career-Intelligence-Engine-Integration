package com.aijobscreening.controller;

import com.aijobscreening.util.HttpResponseUtil;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;

/**
 * Controller handling health and connectivity test endpoints.
 * 
 * Endpoint:
 * - GET /api/test : Verifies the Core Java REST API server is up and running.
 * 
 * Response:
 * - Status 200 OK
 * - Body: {"status":"ok","message":"Java REST API is running"}
 */
public class HealthController implements HttpHandler {

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod();

        // Handle CORS Pre-flight OPTIONS request
        if ("OPTIONS".equalsIgnoreCase(method)) {
            HttpResponseUtil.sendEmptyResponse(exchange, 204);
            return;
        }

        // Only allow GET requests for the test endpoint
        if ("GET".equalsIgnoreCase(method)) {
            String jsonResponse = "{\"status\":\"ok\",\"message\":\"Java REST API is running\"}";
            HttpResponseUtil.sendJsonResponse(exchange, 200, jsonResponse);
        } else {
            // Reject any other HTTP method with 405 Method Not Allowed
            HttpResponseUtil.sendErrorResponse(exchange, 405, "Method Not Allowed. Only GET is supported.");
        }
    }
}
