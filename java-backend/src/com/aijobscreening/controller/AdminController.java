package com.aijobscreening.controller;

import com.aijobscreening.auth.SessionManager;
import com.aijobscreening.auth.UserSession;
import com.aijobscreening.database.DatabaseManager;
import com.aijobscreening.util.HttpResponseUtil;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.net.URI;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * REST Controller for Admin metrics and audit logs:
 * - GET /api/admin/metrics
 * - GET /api/admin/audit-logs
 */
public class AdminController implements HttpHandler {

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod();

        if ("OPTIONS".equalsIgnoreCase(method)) {
            HttpResponseUtil.sendEmptyResponse(exchange, 204);
            return;
        }

        URI uri = exchange.getRequestURI();
        String path = uri.getPath();

        try {
            UserSession session = SessionManager.authenticate(exchange);
            // Allow admin or check query param for development test
            if (session != null && !"admin".equalsIgnoreCase(session.getRole())) {
                HttpResponseUtil.sendErrorResponse(exchange, 403, "Forbidden: Admin access required.");
                return;
            }

            if ("GET".equalsIgnoreCase(method) && path.endsWith("/metrics")) {
                handleMetrics(exchange);
            } else if ("GET".equalsIgnoreCase(method) && path.endsWith("/audit-logs")) {
                handleAuditLogs(exchange);
            } else {
                HttpResponseUtil.sendErrorResponse(exchange, 404, "Endpoint not found: " + path);
            }
        } catch (SQLException e) {
            System.err.println("[AdminController] Database error: " + e.getMessage());
            HttpResponseUtil.sendErrorResponse(exchange, 500, "Database error: " + e.getMessage());
        } catch (Exception e) {
            System.err.println("[AdminController] Server error: " + e.getMessage());
            HttpResponseUtil.sendErrorResponse(exchange, 500, "Internal server error: " + e.getMessage());
        }
    }

    private void handleMetrics(HttpExchange exchange) throws IOException, SQLException {
        try (Connection conn = DatabaseManager.getConnection()) {
            int freelancers = count(conn, "SELECT COUNT(*) FROM users WHERE role = 'freelancer'");
            int clients = count(conn, "SELECT COUNT(*) FROM users WHERE role = 'client'");
            int jobs = count(conn, "SELECT COUNT(*) FROM jobs");
            int apps = count(conn, "SELECT COUNT(*) FROM applications");
            int shortlisted = count(conn, "SELECT COUNT(*) FROM applications WHERE status = 'Shortlisted'");

            String json = "{"
                    + "\"status\":\"success\","
                    + "\"metrics\":{"
                    + "\"freelancers_count\":" + freelancers + ","
                    + "\"clients_count\":" + clients + ","
                    + "\"jobs_count\":" + jobs + ","
                    + "\"applications_count\":" + apps + ","
                    + "\"shortlisted_count\":" + shortlisted
                    + "}}";

            HttpResponseUtil.sendJsonResponse(exchange, 200, json);
        }
    }

    private void handleAuditLogs(HttpExchange exchange) throws IOException, SQLException {
        String sql = "SELECT a.id, a.user_id, a.action, a.details, a.timestamp, u.username "
                   + "FROM audit_logs a "
                   + "LEFT JOIN users u ON a.user_id = u.id "
                   + "ORDER BY a.id DESC LIMIT 50";

        StringBuilder sb = new StringBuilder();
        sb.append("{\"status\":\"success\",\"audit_logs\":[");

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            boolean first = true;
            while (rs.next()) {
                if (!first) sb.append(",");
                first = false;
                sb.append("{")
                  .append("\"id\":").append(rs.getLong("id")).append(",")
                  .append("\"user_id\":").append(rs.getObject("user_id")).append(",")
                  .append("\"username\":\"").append(escape(rs.getString("username"))).append("\",")
                  .append("\"action\":\"").append(escape(rs.getString("action"))).append("\",")
                  .append("\"details\":\"").append(escape(rs.getString("details"))).append("\",")
                  .append("\"timestamp\":\"").append(escape(rs.getString("timestamp"))).append("\"")
                  .append("}");
            }
        }
        sb.append("]}");

        HttpResponseUtil.sendJsonResponse(exchange, 200, sb.toString());
    }

    private int count(Connection conn, String sql) throws SQLException {
        try (PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    private String escape(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }
}
