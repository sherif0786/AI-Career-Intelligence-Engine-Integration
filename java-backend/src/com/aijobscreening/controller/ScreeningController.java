package com.aijobscreening.controller;

import com.aijobscreening.model.ScreeningEvaluation;
import com.aijobscreening.service.ScreeningService;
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
 * Controller handling REST API endpoints for AI resume screening.
 * 
 * Endpoints:
 * - POST /api/screening/evaluate          : Evaluates resume text against job criteria via Gemini.
 * - GET  /api/screening/result/{id}       : Retrieves screening outcome for an application.
 * - GET  /api/screening/job/{id}/candidates : Retrieves shortlisted applicants for a job.
 */
public class ScreeningController implements HttpHandler {

    private final ScreeningService screeningService;

    public ScreeningController() {
        this.screeningService = new ScreeningService();
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod();

        // 1. Handle CORS Pre-flight
        if ("OPTIONS".equalsIgnoreCase(method)) {
            HttpResponseUtil.sendEmptyResponse(exchange, 204);
            return;
        }

        URI uri = exchange.getRequestURI();
        String path = uri.getPath();

        try {
            if ("POST".equalsIgnoreCase(method) && path.endsWith("/evaluate")) {
                handleEvaluate(exchange);
            } else if ("GET".equalsIgnoreCase(method) && path.contains("/result/")) {
                handleGetResult(exchange, path);
            } else if ("GET".equalsIgnoreCase(method) && path.contains("/candidates")) {
                handleGetCandidates(exchange, path, uri.getQuery());
            } else {
                HttpResponseUtil.sendErrorResponse(exchange, 404, "Endpoint not found: " + path);
            }
        } catch (IllegalArgumentException e) {
            HttpResponseUtil.sendErrorResponse(exchange, 400, e.getMessage());
        } catch (SecurityException e) {
            HttpResponseUtil.sendErrorResponse(exchange, 403, e.getMessage());
        } catch (SQLException e) {
            System.err.println("[ScreeningController] Database error: " + e.getMessage());
            HttpResponseUtil.sendErrorResponse(exchange, 500, "Database error: " + e.getMessage());
        } catch (Exception e) {
            System.err.println("[ScreeningController] Server error: " + e.getMessage());
            HttpResponseUtil.sendErrorResponse(exchange, 500, "Internal server error: " + e.getMessage());
        }
    }

    /**
     * POST /api/screening/evaluate
     * Body: {"job_id": 1, "resume_text": "...", "application_id": 5, "user_id": 8}
     */
    private void handleEvaluate(HttpExchange exchange) throws IOException, SQLException {
        String body = HttpResponseUtil.readRequestBody(exchange);
        if (body.isEmpty()) {
            HttpResponseUtil.sendErrorResponse(exchange, 400, "Request body is required.");
            return;
        }

        Map<String, String> jsonMap = parseSimpleJson(body);

        String jobIdStr = jsonMap.get("job_id");
        if (jobIdStr == null || jobIdStr.isEmpty()) {
            HttpResponseUtil.sendErrorResponse(exchange, 400, "Missing required field: job_id");
            return;
        }

        long jobId;
        try {
            jobId = Long.parseLong(jobIdStr);
        } catch (NumberFormatException e) {
            HttpResponseUtil.sendErrorResponse(exchange, 400, "Invalid job_id format.");
            return;
        }

        String resumeText = jsonMap.get("resume_text");
        if (resumeText == null || resumeText.trim().isEmpty()) {
            HttpResponseUtil.sendErrorResponse(exchange, 400, "Missing required field: resume_text");
            return;
        }

        Long applicationId = null;
        if (jsonMap.containsKey("application_id")) {
            try {
                applicationId = Long.parseLong(jsonMap.get("application_id"));
            } catch (NumberFormatException ignored) {}
        }

        Long userId = null;
        if (jsonMap.containsKey("user_id")) {
            try {
                userId = Long.parseLong(jsonMap.get("user_id"));
            } catch (NumberFormatException ignored) {}
        }

        ScreeningEvaluation evaluation = screeningService.evaluateResume(jobId, resumeText, applicationId, userId);

        String jsonResponse = "{"
                + "\"status\":\"success\","
                + "\"job_id\":" + evaluation.getJobId() + ","
                + "\"job_title\":\"" + escapeJson(evaluation.getJobTitle()) + "\","
                + "\"company_name\":\"" + escapeJson(evaluation.getCompanyName()) + "\","
                + "\"decision\":\"" + evaluation.getStatus() + "\","
                + "\"is_shortlisted\":" + evaluation.isShortlisted() + ","
                + "\"reason\":\"" + escapeJson(evaluation.getAiFeedback()) + "\","
                + "\"provider\":\"" + evaluation.getProvider() + "\""
                + (evaluation.getApplicationId() != null ? ",\"application_id\":" + evaluation.getApplicationId() : "")
                + "}";

        HttpResponseUtil.sendJsonResponse(exchange, 200, jsonResponse);
    }

    /**
     * GET /api/screening/result/{applicationId}
     */
    private void handleGetResult(HttpExchange exchange, String path) throws IOException, SQLException {
        // Extract applicationId from path: /api/screening/result/123
        int idx = path.lastIndexOf("/result/");
        String idStr = path.substring(idx + 8).trim();
        long appId;
        try {
            appId = Long.parseLong(idStr);
        } catch (NumberFormatException e) {
            HttpResponseUtil.sendErrorResponse(exchange, 400, "Invalid application ID format: " + idStr);
            return;
        }

        // Optional query user_id for authorization
        Long userId = extractQueryParamLong(exchange.getRequestURI().getQuery(), "user_id");

        Map<String, Object> result = screeningService.getScreeningResult(appId, userId);
        if (result == null) {
            HttpResponseUtil.sendErrorResponse(exchange, 404, "Application with ID " + appId + " not found.");
            return;
        }

        String jsonResponse = "{"
                + "\"status\":\"success\","
                + "\"application_id\":" + result.get("application_id") + ","
                + "\"job_id\":" + result.get("job_id") + ","
                + "\"candidate_name\":\"" + escapeJson((String) result.get("candidate_name")) + "\","
                + "\"job_title\":\"" + escapeJson((String) result.get("job_title")) + "\","
                + "\"company_name\":\"" + escapeJson((String) result.get("company_name")) + "\","
                + "\"screening_status\":\"" + escapeJson((String) result.get("status")) + "\","
                + "\"ai_feedback\":\"" + escapeJson((String) result.get("matched_skills")) + "\","
                + "\"created_at\":\"" + result.get("created_at") + "\""
                + "}";

        HttpResponseUtil.sendJsonResponse(exchange, 200, jsonResponse);
    }

    /**
     * GET /api/screening/job/{jobId}/candidates?client_id=6
     */
    private void handleGetCandidates(HttpExchange exchange, String path, String query) throws IOException, SQLException {
        // Extract jobId from path: /api/screening/job/1/candidates
        String[] segments = path.split("/");
        long jobId = -1;
        for (int i = 0; i < segments.length; i++) {
            if ("job".equalsIgnoreCase(segments[i]) && i + 1 < segments.length) {
                try {
                    jobId = Long.parseLong(segments[i + 1]);
                    break;
                } catch (NumberFormatException ignored) {}
            }
        }

        if (jobId <= 0) {
            HttpResponseUtil.sendErrorResponse(exchange, 400, "Invalid or missing job ID in path.");
            return;
        }

        Long clientId = extractQueryParamLong(query, "client_id");

        List<Map<String, Object>> candidates = screeningService.getShortlistedCandidates(jobId, clientId);
        if (candidates == null) {
            HttpResponseUtil.sendErrorResponse(exchange, 403, "Forbidden: Client does not own this job listing or job not found.");
            return;
        }

        StringBuilder json = new StringBuilder();
        json.append("{\"status\":\"success\",\"job_id\":").append(jobId).append(",\"count\":").append(candidates.size()).append(",\"shortlisted_candidates\":[");

        for (int i = 0; i < candidates.size(); i++) {
            Map<String, Object> c = candidates.get(i);
            if (i > 0) json.append(",");
            json.append("{")
                .append("\"id\":").append(c.get("id")).append(",")
                .append("\"freelancer_id\":").append(c.get("freelancer_id")).append(",")
                .append("\"name\":\"").append(escapeJson((String) c.get("name"))).append("\",")
                .append("\"email\":\"").append(escapeJson((String) c.get("email"))).append("\",")
                .append("\"resume_filename\":\"").append(escapeJson((String) c.get("resume_filename"))).append("\",")
                .append("\"status\":\"").append(escapeJson((String) c.get("status"))).append("\",")
                .append("\"matched_skills\":\"").append(escapeJson((String) c.get("matched_skills"))).append("\",")
                .append("\"created_at\":\"").append(c.get("created_at")).append("\"")
                .append("}");
        }
        json.append("]}");

        HttpResponseUtil.sendJsonResponse(exchange, 200, json.toString());
    }

    private Long extractQueryParamLong(String query, String paramName) {
        if (query == null) return null;
        for (String pair : query.split("&")) {
            String[] kv = pair.split("=");
            if (kv.length == 2 && paramName.equalsIgnoreCase(kv[0])) {
                try {
                    return Long.parseLong(kv[1]);
                } catch (NumberFormatException ignored) {}
            }
        }
        return null;
    }

    private Map<String, String> parseSimpleJson(String json) {
        Map<String, String> map = new HashMap<>();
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

    private String escapeJson(String raw) {
        if (raw == null) return "";
        return raw.replace("\\", "\\\\")
                  .replace("\"", "\\\"")
                  .replace("\n", "\\n")
                  .replace("\r", "\\r")
                  .replace("\t", "\\t");
    }
}
