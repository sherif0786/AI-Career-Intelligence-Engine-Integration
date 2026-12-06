package com.aijobscreening.controller;

import com.aijobscreening.auth.SessionManager;
import com.aijobscreening.auth.UserSession;
import com.aijobscreening.database.JobDao;
import com.aijobscreening.util.HttpResponseUtil;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.net.URI;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * REST Controller for Job listings & management:
 * - GET  /api/jobs
 * - GET  /api/jobs/{id}
 * - GET  /api/jobs/companies
 * - GET  /api/jobs/my
 * - POST /api/jobs
 */
public class JobController implements HttpHandler {

    private final JobDao jobDao;

    public JobController() {
        this.jobDao = new JobDao();
    }

    public JobController(JobDao jobDao) {
        this.jobDao = jobDao;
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
                if (path.endsWith("/companies")) {
                    handleCompanies(exchange);
                } else if (path.endsWith("/my")) {
                    handleMyJobs(exchange);
                } else if (path.matches(".*/api/jobs/\\d+$")) {
                    handleGetJob(exchange, path);
                } else {
                    handleListJobs(exchange, uri.getQuery());
                }
            } else if ("POST".equalsIgnoreCase(method)) {
                handleCreateJob(exchange);
            } else {
                HttpResponseUtil.sendErrorResponse(exchange, 405, "Method not allowed: " + method);
            }
        } catch (IllegalArgumentException e) {
            HttpResponseUtil.sendErrorResponse(exchange, 400, e.getMessage());
        } catch (SecurityException e) {
            HttpResponseUtil.sendErrorResponse(exchange, 403, e.getMessage());
        } catch (SQLException e) {
            System.err.println("[JobController] Database error: " + e.getMessage());
            HttpResponseUtil.sendErrorResponse(exchange, 500, "Database error: " + e.getMessage());
        } catch (Exception e) {
            System.err.println("[JobController] Server error: " + e.getMessage());
            HttpResponseUtil.sendErrorResponse(exchange, 500, "Internal server error: " + e.getMessage());
        }
    }

    private void handleListJobs(HttpExchange exchange, String query) throws IOException, SQLException {
        String companyFilter = null;
        if (query != null) {
            for (String pair : query.split("&")) {
                String[] kv = pair.split("=");
                if (kv.length == 2 && "company".equalsIgnoreCase(kv[0])) {
                    companyFilter = java.net.URLDecoder.decode(kv[1], java.nio.charset.StandardCharsets.UTF_8);
                }
            }
        }

        List<Map<String, Object>> jobs = jobDao.getAllJobs(companyFilter);
        StringBuilder sb = new StringBuilder();
        sb.append("{\"status\":\"success\",\"count\":").append(jobs.size()).append(",\"jobs\":[");

        for (int i = 0; i < jobs.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(mapToJson(jobs.get(i)));
        }
        sb.append("]}");

        HttpResponseUtil.sendJsonResponse(exchange, 200, sb.toString());
    }

    private void handleGetJob(HttpExchange exchange, String path) throws IOException, SQLException {
        String idStr = path.substring(path.lastIndexOf('/') + 1);
        long jobId = Long.parseLong(idStr);

        Map<String, Object> job = jobDao.getJobById(jobId);
        if (job == null) {
            HttpResponseUtil.sendErrorResponse(exchange, 404, "Job with ID " + jobId + " not found.");
            return;
        }

        String json = "{\"status\":\"success\",\"job\":" + mapToJson(job) + "}";
        HttpResponseUtil.sendJsonResponse(exchange, 200, json);
    }

    private void handleMyJobs(HttpExchange exchange) throws IOException, SQLException {
        UserSession session = SessionManager.authenticate(exchange);
        if (session == null || !"client".equalsIgnoreCase(session.getRole())) {
            HttpResponseUtil.sendErrorResponse(exchange, 403, "Forbidden: Only clients can view their posted jobs.");
            return;
        }

        List<Map<String, Object>> jobs = jobDao.getJobsByClientId(session.getUserId());
        StringBuilder sb = new StringBuilder();
        sb.append("{\"status\":\"success\",\"count\":").append(jobs.size()).append(",\"jobs\":[");
        for (int i = 0; i < jobs.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(mapToJson(jobs.get(i)));
        }
        sb.append("]}");

        HttpResponseUtil.sendJsonResponse(exchange, 200, sb.toString());
    }

    private void handleCompanies(HttpExchange exchange) throws IOException, SQLException {
        List<String> companies = jobDao.getDistinctCompanies();
        List<Map<String, Object>> allJobs = jobDao.getAllJobs(null);

        Map<String, Integer> counts = new HashMap<>();
        for (Map<String, Object> j : allJobs) {
            String c = (String) j.get("company_name");
            if (c != null && !c.isEmpty()) {
                counts.put(c, counts.getOrDefault(c, 0) + 1);
            }
        }

        StringBuilder sb = new StringBuilder();
        sb.append("{\"status\":\"success\",\"companies\":[");
        for (int i = 0; i < companies.size(); i++) {
            String c = companies.get(i);
            if (i > 0) sb.append(",");
            sb.append("{\"name\":\"").append(escape(c)).append("\",\"job_count\":").append(counts.getOrDefault(c, 0)).append("}");
        }
        sb.append("]}");

        HttpResponseUtil.sendJsonResponse(exchange, 200, sb.toString());
    }

    private void handleCreateJob(HttpExchange exchange) throws IOException, SQLException {
        UserSession session = SessionManager.authenticate(exchange);
        if (session == null || !"client".equalsIgnoreCase(session.getRole())) {
            HttpResponseUtil.sendErrorResponse(exchange, 403, "Forbidden: Only clients can post jobs.");
            return;
        }

        String body = HttpResponseUtil.readRequestBody(exchange);
        Map<String, String> json = parseSimpleJson(body);

        String title = json.get("title");
        String description = json.get("description");
        String requiredSkills = json.get("required_skills");
        String experience = json.get("experience");
        String budget = json.get("budget");
        String companyName = session.getCompanyName();
        if (companyName == null || companyName.trim().isEmpty()) {
            companyName = json.getOrDefault("company_name", "TechCorp");
        }

        if (title == null || title.trim().isEmpty()) {
            HttpResponseUtil.sendErrorResponse(exchange, 400, "Job title is required.");
            return;
        }
        if (description == null || description.trim().isEmpty()) {
            HttpResponseUtil.sendErrorResponse(exchange, 400, "Job description is required.");
            return;
        }
        if (requiredSkills == null || requiredSkills.trim().isEmpty()) {
            HttpResponseUtil.sendErrorResponse(exchange, 400, "Required technical skills are required.");
            return;
        }

        long jobId = jobDao.createJob(session.getUserId(), companyName, title.trim(), description.trim(),
                requiredSkills.trim(), experience, budget);

        if (jobId <= 0) {
            HttpResponseUtil.sendErrorResponse(exchange, 500, "Failed to create job listing.");
            return;
        }

        String res = "{\"status\":\"success\",\"job_id\":" + jobId + ",\"message\":\"Job posted successfully.\"}";
        HttpResponseUtil.sendJsonResponse(exchange, 201, res);
    }

    private String mapToJson(Map<String, Object> map) {
        StringBuilder sb = new StringBuilder("{");
        boolean first = true;
        for (Map.Entry<String, Object> entry : map.entrySet()) {
            if (!first) sb.append(",");
            first = false;
            sb.append("\"").append(entry.getKey()).append("\":");
            Object val = entry.getValue();
            if (val == null) {
                sb.append("null");
            } else if (val instanceof Number || val instanceof Boolean) {
                sb.append(val);
            } else {
                sb.append("\"").append(escape(val.toString())).append("\"");
            }
        }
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
