package com.aijobscreening.auth;

import com.sun.net.httpserver.HttpExchange;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Thread-safe In-Memory Session & Token Manager.
 * Handles token extraction from Authorization headers, Cookies, and query params.
 */
public class SessionManager {

    private static final Map<String, UserSession> ACTIVE_SESSIONS = new ConcurrentHashMap<>();
    private static final long SESSION_TIMEOUT_MS = 30L * 24 * 60 * 60 * 1000; // 30 days matching Flask

    public static UserSession createSession(long userId, String username, String role, String name, String companyName) {
        String token = UUID.randomUUID().toString();
        UserSession session = new UserSession(token, userId, username, role, name, companyName);
        ACTIVE_SESSIONS.put(token, session);
        return session;
    }

    public static UserSession getSession(String token) {
        if (token == null || token.trim().isEmpty()) return null;
        UserSession session = ACTIVE_SESSIONS.get(token.trim());
        if (session != null && session.isExpired(SESSION_TIMEOUT_MS)) {
            ACTIVE_SESSIONS.remove(token.trim());
            return null;
        }
        return session;
    }

    public static void removeSession(String token) {
        if (token != null) {
            ACTIVE_SESSIONS.remove(token.trim());
        }
    }

    /**
     * Resolves authenticated UserSession from incoming HTTP request.
     */
    public static UserSession authenticate(HttpExchange exchange) {
        String token = extractToken(exchange);
        return getSession(token);
    }

    /**
     * Extracts token from:
     * 1. Authorization: Bearer <token>
     * 2. Cookie: session_token=<token>
     * 3. Query string: ?token=<token>
     */
    public static String extractToken(HttpExchange exchange) {
        // 1. Authorization Header
        String authHeader = exchange.getRequestHeaders().getFirst("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            return authHeader.substring(7).trim();
        }

        // 2. Cookie Header
        String cookieHeader = exchange.getRequestHeaders().getFirst("Cookie");
        if (cookieHeader != null) {
            for (String cookie : cookieHeader.split(";")) {
                String[] pair = cookie.trim().split("=");
                if (pair.length == 2 && ("session_token".equalsIgnoreCase(pair[0]) || "token".equalsIgnoreCase(pair[0]))) {
                    return pair[1].trim();
                }
            }
        }

        // 3. Query Param
        String query = exchange.getRequestURI().getQuery();
        if (query != null) {
            for (String param : query.split("&")) {
                String[] pair = param.split("=");
                if (pair.length == 2 && "token".equalsIgnoreCase(pair[0])) {
                    return pair[1].trim();
                }
            }
        }

        return null;
    }
}
