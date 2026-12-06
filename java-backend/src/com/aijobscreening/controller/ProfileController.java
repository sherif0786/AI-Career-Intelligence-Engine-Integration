package com.aijobscreening.controller;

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
 * REST Controller for User Profiles:
 * - GET  /api/profile
 * - PUT  /api/profile
 * - GET  /api/profile/freelancer/{id}
 * - POST /api/profile/upload-resume
 */
public class ProfileController implements HttpHandler {

    private final UserDao userDao;

    public ProfileController() {
        this.userDao = new UserDao();
    }

    public ProfileController(UserDao userDao) {
        this.userDao = userDao;
    }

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
            if ("GET".equalsIgnoreCase(method)) {
                if (path.contains("/freelancer/")) {
                    handleGetFreelancerProfile(exchange, path);
                } else {
                    handleGetMyProfile(exchange);
                }
            } else if ("PUT".equalsIgnoreCase(method) || "POST".equalsIgnoreCase(method)) {
                if (path.endsWith("/upload-resume")) {
                    handleUploadResume(exchange);
                } else {
                    handleUpdateProfile(exchange);
                }
            } else {
                HttpResponseUtil.sendErrorResponse(exchange, 405, "Method not allowed: " + method);
            }
        } catch (IllegalArgumentException e) {
            HttpResponseUtil.sendErrorResponse(exchange, 400, e.getMessage());
        } catch (SecurityException e) {
            HttpResponseUtil.sendErrorResponse(exchange, 403, e.getMessage());
        } catch (SQLException e) {
            System.err.println("[ProfileController] Database error: " + e.getMessage());
            HttpResponseUtil.sendErrorResponse(exchange, 500, "Database error: " + e.getMessage());
        } catch (Exception e) {
            System.err.println("[ProfileController] Server error: " + e.getMessage());
            HttpResponseUtil.sendErrorResponse(exchange, 500, "Internal server error: " + e.getMessage());
        }
    }

    private void handleGetMyProfile(HttpExchange exchange) throws IOException, SQLException {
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

        String json = "{\"status\":\"success\",\"user\":" + userToJson(user) + "}";
        HttpResponseUtil.sendJsonResponse(exchange, 200, json);
    }

    private void handleUpdateProfile(HttpExchange exchange) throws IOException, SQLException {
        UserSession session = SessionManager.authenticate(exchange);
        if (session == null) {
            HttpResponseUtil.sendErrorResponse(exchange, 401, "Unauthorized: Please log in.");
            return;
        }

        String body = HttpResponseUtil.readRequestBody(exchange);
        Map<String, String> fields = parseSimpleJson(body);

        boolean updated = userDao.updateProfile(session.getUserId(), fields);
        if (!updated) {
            HttpResponseUtil.sendErrorResponse(exchange, 500, "Failed to update profile.");
            return;
        }

        userDao.recordAuditLog(session.getUserId(), "PROFILE_UPDATED", "Profile updated via REST API.");

        User refreshed = userDao.findById(session.getUserId());
        String json = "{\"status\":\"success\",\"message\":\"Profile updated successfully.\",\"user\":" + userToJson(refreshed) + "}";
        HttpResponseUtil.sendJsonResponse(exchange, 200, json);
    }

    private void handleGetFreelancerProfile(HttpExchange exchange, String path) throws IOException, SQLException {
        String idStr = path.substring(path.lastIndexOf('/') + 1);
        long freelancerId = Long.parseLong(idStr);

        User freelancer = userDao.findById(freelancerId);
        if (freelancer == null || !"freelancer".equalsIgnoreCase(freelancer.getRole())) {
            HttpResponseUtil.sendErrorResponse(exchange, 404, "Freelancer profile not found.");
            return;
        }

        String json = "{\"status\":\"success\",\"freelancer\":" + userToJson(freelancer) + "}";
        HttpResponseUtil.sendJsonResponse(exchange, 200, json);
    }

    private void handleUploadResume(HttpExchange exchange) throws IOException, SQLException {
        UserSession session = SessionManager.authenticate(exchange);
        if (session == null) {
            HttpResponseUtil.sendErrorResponse(exchange, 401, "Unauthorized: Please log in.");
            return;
        }

        String body = HttpResponseUtil.readRequestBody(exchange);
        Map<String, String> json = parseSimpleJson(body);
        String filename = json.getOrDefault("resume_filename", "user_" + session.getUserId() + "_resume.pdf");
        String base64 = json.get("resume_base64");

        if (base64 != null && !base64.trim().isEmpty()) {
            try {
                if (base64.contains(",")) {
                    base64 = base64.substring(base64.indexOf(",") + 1);
                }
                byte[] bytes = java.util.Base64.getDecoder().decode(base64.trim());
                java.io.File uploads = new java.io.File("uploads");
                if (!uploads.exists()) uploads = new java.io.File("../uploads");
                if (uploads.exists() && uploads.isDirectory()) {
                    String cleanName = "user_" + session.getUserId() + "_" + System.currentTimeMillis() + ".pdf";
                    java.io.File dest = new java.io.File(uploads, cleanName);
                    java.nio.file.Files.write(dest.toPath(), bytes);
                    filename = cleanName;
                }
            } catch (Exception e) {
                System.err.println("[ProfileController] Resume upload write error: " + e.getMessage());
            }
        }

        userDao.updateResumeFile(session.getUserId(), filename);
        userDao.recordAuditLog(session.getUserId(), "RESUME_UPLOADED", "Filename: " + filename);

        HttpResponseUtil.sendJsonResponse(exchange, 200, "{\"status\":\"success\",\"resume_file\":\"" + escape(filename) + "\"}");
    }

    private String userToJson(User u) {
        StringBuilder sb = new StringBuilder("{");
        sb.append("\"id\":").append(u.getId()).append(",");
        sb.append("\"username\":\"").append(escape(u.getUsername())).append("\",");
        sb.append("\"role\":\"").append(escape(u.getRole())).append("\",");
        sb.append("\"name\":\"").append(escape(u.getName())).append("\",");
        sb.append("\"company_name\":\"").append(escape(u.getCompanyName())).append("\",");
        sb.append("\"headline\":\"").append(escape(u.getHeadline())).append("\",");
        sb.append("\"bio\":\"").append(escape(u.getBio())).append("\",");
        sb.append("\"phone\":\"").append(escape(u.getPhone())).append("\",");
        sb.append("\"location\":\"").append(escape(u.getLocation())).append("\",");
        sb.append("\"skills\":\"").append(escape(u.getSkills())).append("\",");
        sb.append("\"education\":\"").append(escape(u.getEducation())).append("\",");
        sb.append("\"experience\":\"").append(escape(u.getExperience())).append("\",");
        sb.append("\"projects\":\"").append(escape(u.getProjects())).append("\",");
        sb.append("\"certifications\":\"").append(escape(u.getCertifications())).append("\",");
        sb.append("\"achievements\":\"").append(escape(u.getAchievements())).append("\",");
        sb.append("\"languages\":\"").append(escape(u.getLanguages())).append("\",");
        sb.append("\"social_links\":\"").append(escape(u.getSocialLinks())).append("\",");
        sb.append("\"career_preferences\":\"").append(escape(u.getCareerPreferences())).append("\",");
        sb.append("\"resume_file\":\"").append(escape(u.getResumeFile())).append("\",");
        sb.append("\"created_at\":\"").append(escape(u.getCreatedAt())).append("\",");
        sb.append("\"completion_percentage\":").append(u.calculateCompletionPercentage());
        sb.append("}");
        return sb.toString();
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
