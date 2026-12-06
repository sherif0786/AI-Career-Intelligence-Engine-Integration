package com.aijobscreening.controller;

import com.aijobscreening.auth.PasswordUtil;
import com.aijobscreening.auth.SessionManager;
import com.aijobscreening.auth.UserSession;
import com.aijobscreening.database.UserDao;
import com.aijobscreening.model.User;
import com.aijobscreening.util.HttpResponseUtil;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.net.URI;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;

/**
 * REST Controller for User Authentication:
 * - POST /api/auth/register
 * - POST /api/auth/login
 * - POST /api/auth/logout
 * - GET  /api/auth/me
 */
public class AuthController implements HttpHandler {

    private final UserDao userDao;

    public AuthController() {
        this.userDao = new UserDao();
    }

    public AuthController(UserDao userDao) {
        this.userDao = userDao;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod();

        // 1. CORS Pre-flight
        if ("OPTIONS".equalsIgnoreCase(method)) {
            HttpResponseUtil.sendEmptyResponse(exchange, 204);
            return;
        }

        URI uri = exchange.getRequestURI();
        String path = uri.getPath();

        try {
            if ("POST".equalsIgnoreCase(method) && path.endsWith("/register")) {
                handleRegister(exchange);
            } else if ("POST".equalsIgnoreCase(method) && path.endsWith("/login")) {
                handleLogin(exchange);
            } else if ("POST".equalsIgnoreCase(method) && path.endsWith("/logout")) {
                handleLogout(exchange);
            } else if ("GET".equalsIgnoreCase(method) && path.endsWith("/me")) {
                handleMe(exchange);
            } else {
                HttpResponseUtil.sendErrorResponse(exchange, 404, "Endpoint not found: " + path);
            }
        } catch (IllegalArgumentException e) {
            HttpResponseUtil.sendErrorResponse(exchange, 400, e.getMessage());
        } catch (SQLException e) {
            System.err.println("[AuthController] Database error: " + e.getMessage());
            HttpResponseUtil.sendErrorResponse(exchange, 500, "Database error: " + e.getMessage());
        } catch (Exception e) {
            System.err.println("[AuthController] Unexpected error: " + e.getMessage());
            HttpResponseUtil.sendErrorResponse(exchange, 500, "Internal server error: " + e.getMessage());
        }
    }

    private void handleRegister(HttpExchange exchange) throws IOException, SQLException {
        String body = HttpResponseUtil.readRequestBody(exchange);
        Map<String, String> json = parseSimpleJson(body);

        String username = json.get("username");
        String password = json.get("password");
        String role = json.get("role");
        String name = json.get("name");
        String companyName = json.get("company_name");

        if (username == null || username.trim().isEmpty()) {
            HttpResponseUtil.sendErrorResponse(exchange, 400, "Username is required.");
            return;
        }
        if (password == null || password.trim().isEmpty()) {
            HttpResponseUtil.sendErrorResponse(exchange, 400, "Password is required.");
            return;
        }
        if (role == null || (!"freelancer".equalsIgnoreCase(role) && !"client".equalsIgnoreCase(role))) {
            role = "freelancer";
        }

        // Check if username already exists
        User existing = userDao.findByUsername(username.trim());
        if (existing != null) {
            HttpResponseUtil.sendErrorResponse(exchange, 409, "Username already exists.");
            return;
        }

        // Hash password with pure Java scrypt
        String hashedPassword = PasswordUtil.hashPassword(password.trim());

        long userId = userDao.createUser(username.trim(), hashedPassword, role.toLowerCase(), companyName, name);
        if (userId <= 0) {
            HttpResponseUtil.sendErrorResponse(exchange, 500, "Failed to create user account.");
            return;
        }

        // Audit log
        userDao.recordAuditLog(userId, "USER_REGISTERED", "Role: " + role);

        // Auto-login session
        UserSession session = SessionManager.createSession(userId, username.trim(), role.toLowerCase(), name, companyName);
        exchange.getResponseHeaders().add("Set-Cookie", "session_token=" + session.getToken() + "; Path=/; HttpOnly; SameSite=Lax");

        String res = "{"
                + "\"status\":\"success\","
                + "\"token\":\"" + session.getToken() + "\","
                + "\"user\":{"
                + "\"id\":" + userId + ","
                + "\"username\":\"" + escape(username) + "\","
                + "\"role\":\"" + escape(role) + "\","
                + "\"name\":\"" + escape(name != null ? name : "") + "\","
                + "\"company_name\":\"" + escape(companyName != null ? companyName : "") + "\""
                + "}}";

        HttpResponseUtil.sendJsonResponse(exchange, 201, res);
    }

    private void handleLogin(HttpExchange exchange) throws IOException, SQLException {
        String body = HttpResponseUtil.readRequestBody(exchange);
        Map<String, String> json = parseSimpleJson(body);

        String username = json.get("username");
        String password = json.get("password");

        if (username == null || password == null) {
            HttpResponseUtil.sendErrorResponse(exchange, 400, "Username and password are required.");
            return;
        }

        User user = userDao.findByUsername(username.trim());
        if (user == null || !PasswordUtil.checkPassword(user.getPassword(), password.trim())) {
            HttpResponseUtil.sendErrorResponse(exchange, 401, "Invalid username or password.");
            return;
        }

        // Audit log
        userDao.recordAuditLog(user.getId(), "USER_LOGIN", "Successful authentication.");

        // Create session
        UserSession session = SessionManager.createSession(
                user.getId(), user.getUsername(), user.getRole(), user.getName(), user.getCompanyName()
        );
        exchange.getResponseHeaders().add("Set-Cookie", "session_token=" + session.getToken() + "; Path=/; HttpOnly; SameSite=Lax");

        String res = "{"
                + "\"status\":\"success\","
                + "\"token\":\"" + session.getToken() + "\","
                + "\"user\":{"
                + "\"id\":" + user.getId() + ","
                + "\"username\":\"" + escape(user.getUsername()) + "\","
                + "\"role\":\"" + escape(user.getRole()) + "\","
                + "\"name\":\"" + escape(user.getName()) + "\","
                + "\"company_name\":\"" + escape(user.getCompanyName()) + "\""
                + "}}";

        HttpResponseUtil.sendJsonResponse(exchange, 200, res);
    }

    private void handleLogout(HttpExchange exchange) throws IOException {
        String token = SessionManager.extractToken(exchange);
        if (token != null) {
            SessionManager.removeSession(token);
        }
        exchange.getResponseHeaders().add("Set-Cookie", "session_token=; Path=/; Max-Age=0; HttpOnly; SameSite=Lax");
        HttpResponseUtil.sendJsonResponse(exchange, 200, "{\"status\":\"success\",\"message\":\"Logged out successfully.\"}");
    }

    private void handleMe(HttpExchange exchange) throws IOException, SQLException {
        UserSession session = SessionManager.authenticate(exchange);
        if (session == null) {
            HttpResponseUtil.sendErrorResponse(exchange, 401, "Unauthorized: Please log in.");
            return;
        }

        User user = userDao.findById(session.getUserId());
        if (user == null) {
            HttpResponseUtil.sendErrorResponse(exchange, 404, "User not found.");
            return;
        }

        StringBuilder sb = new StringBuilder();
        sb.append("{\"status\":\"success\",\"user\":{");
        sb.append("\"id\":").append(user.getId()).append(",");
        sb.append("\"username\":\"").append(escape(user.getUsername())).append("\",");
        sb.append("\"role\":\"").append(escape(user.getRole())).append("\",");
        sb.append("\"name\":\"").append(escape(user.getName())).append("\",");
        sb.append("\"company_name\":\"").append(escape(user.getCompanyName())).append("\",");
        sb.append("\"headline\":\"").append(escape(user.getHeadline())).append("\",");
        sb.append("\"bio\":\"").append(escape(user.getBio())).append("\",");
        sb.append("\"phone\":\"").append(escape(user.getPhone())).append("\",");
        sb.append("\"location\":\"").append(escape(user.getLocation())).append("\",");
        sb.append("\"skills\":\"").append(escape(user.getSkills())).append("\",");
        sb.append("\"education\":\"").append(escape(user.getEducation())).append("\",");
        sb.append("\"experience\":\"").append(escape(user.getExperience())).append("\",");
        sb.append("\"projects\":\"").append(escape(user.getProjects())).append("\",");
        sb.append("\"certifications\":\"").append(escape(user.getCertifications())).append("\",");
        sb.append("\"achievements\":\"").append(escape(user.getAchievements())).append("\",");
        sb.append("\"languages\":\"").append(escape(user.getLanguages())).append("\",");
        sb.append("\"social_links\":\"").append(escape(user.getSocialLinks())).append("\",");
        sb.append("\"career_preferences\":\"").append(escape(user.getCareerPreferences())).append("\",");
        sb.append("\"resume_file\":\"").append(escape(user.getResumeFile())).append("\",");
        sb.append("\"created_at\":\"").append(escape(user.getCreatedAt())).append("\",");
        sb.append("\"completion_percentage\":").append(user.calculateCompletionPercentage());
        sb.append("}}");

        HttpResponseUtil.sendJsonResponse(exchange, 200, sb.toString());
    }

    private Map<String, String> parseSimpleJson(String json) {
        Map<String, String> map = new HashMap<>();
        if (json == null) return map;
        String trimmed = json.trim();
        if (trimmed.startsWith("{")) trimmed = trimmed.substring(1);
        if (trimmed.endsWith("}")) trimmed = trimmed.substring(0, trimmed.length() - 1);

        String[] tokens = trimmed.split(",(?=(?:[^\"]*\"[^\"]*\")*[^\"]*$)");
        for (String token : tokens) {
            String[] kv = token.split(":(?=(?:[^\"]*\"[^\"]*\")*[^\"]*$)");
            if (kv.length == 2) {
                String k = kv[0].trim().replace("\"", "");
                String v = kv[1].trim();
                if (v.startsWith("\"") && v.endsWith("\"")) {
                    v = v.substring(1, v.length() - 1);
                }
                map.put(k, v);
            }
        }
        return map;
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
