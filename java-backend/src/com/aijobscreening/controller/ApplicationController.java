package com.aijobscreening.controller;

import com.aijobscreening.ai.GeminiService;
import com.aijobscreening.auth.SessionManager;
import com.aijobscreening.auth.UserSession;
import com.aijobscreening.database.ApplicationDao;
import com.aijobscreening.database.CareerIntelligenceDao;
import com.aijobscreening.database.JobDao;
import com.aijobscreening.database.UserDao;
import com.aijobscreening.service.CareerIntelligenceService;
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
 * REST Controller for candidate job applications:
 * - POST /api/applications/apply
 * - GET  /api/applications/my
 * - GET  /api/applications/{id}
 */
public class ApplicationController implements HttpHandler {

    private final ApplicationDao appDao;
    private final JobDao jobDao;
    private final UserDao userDao;
    private final GeminiService geminiService;
    private final CareerIntelligenceService ciService;
    private final CareerIntelligenceDao ciDao;

    public ApplicationController() {
        this.appDao = new ApplicationDao();
        this.jobDao = new JobDao();
        this.userDao = new UserDao();
        this.geminiService = new GeminiService();
        this.ciService = new CareerIntelligenceService();
        this.ciDao = new CareerIntelligenceDao();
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
            if ("POST".equalsIgnoreCase(method) && path.endsWith("/apply")) {
                handleApply(exchange);
            } else if ("GET".equalsIgnoreCase(method) && path.endsWith("/my")) {
                handleMyApplications(exchange);
            } else if ("GET".equalsIgnoreCase(method) && path.matches(".*/api/applications/\\d+$")) {
                handleGetApplication(exchange, path);
            } else {
                HttpResponseUtil.sendErrorResponse(exchange, 404, "Endpoint not found: " + path);
            }
        } catch (IllegalArgumentException e) {
            HttpResponseUtil.sendErrorResponse(exchange, 400, e.getMessage());
        } catch (SecurityException e) {
            HttpResponseUtil.sendErrorResponse(exchange, 403, e.getMessage());
        } catch (SQLException e) {
            System.err.println("[ApplicationController] Database error: " + e.getMessage());
            HttpResponseUtil.sendErrorResponse(exchange, 500, "Database error: " + e.getMessage());
        } catch (Exception e) {
            System.err.println("[ApplicationController] Server error: " + e.getMessage());
            HttpResponseUtil.sendErrorResponse(exchange, 500, "Internal server error: " + e.getMessage());
        }
    }

    private void handleApply(HttpExchange exchange) throws IOException, SQLException {
        UserSession session = SessionManager.authenticate(exchange);
        if (session == null || !"freelancer".equalsIgnoreCase(session.getRole())) {
            HttpResponseUtil.sendErrorResponse(exchange, 403, "Forbidden: Only authenticated freelancers can apply for jobs.");
            return;
        }

        String body = HttpResponseUtil.readRequestBody(exchange);
        Map<String, String> json = parseSimpleJson(body);

        String jobIdStr = json.get("job_id");
        if (jobIdStr == null) {
            HttpResponseUtil.sendErrorResponse(exchange, 400, "job_id is required.");
            return;
        }
        long jobId = Long.parseLong(jobIdStr);

        Map<String, Object> job = jobDao.getJobById(jobId);
        if (job == null) {
            HttpResponseUtil.sendErrorResponse(exchange, 404, "Job with ID " + jobId + " not found.");
            return;
        }

        if (appDao.hasApplied(jobId, session.getUserId())) {
            HttpResponseUtil.sendErrorResponse(exchange, 409, "You have already applied for this role.");
            return;
        }

        String name = json.getOrDefault("name", session.getName());
        String email = json.get("email");
        String resumeText = json.get("resume_text");
        String resumeFilename = json.getOrDefault("resume_filename", "resume.pdf");
        String resumeBase64 = json.get("resume_base64");

        if (name == null || name.trim().isEmpty()) name = session.getName();
        if (name == null || name.trim().isEmpty()) name = session.getUsername();
        if (email == null || email.trim().isEmpty()) email = session.getUsername() + "@example.com";

        // Handle base64 encoded PDF file if passed from frontend
        if (resumeBase64 != null && !resumeBase64.trim().isEmpty()) {
            try {
                if (resumeBase64.contains(",")) {
                    resumeBase64 = resumeBase64.substring(resumeBase64.indexOf(",") + 1);
                }
                byte[] decodedPdf = java.util.Base64.getDecoder().decode(resumeBase64.trim());
                String extracted = com.aijobscreening.util.PdfUtil.extractText(decodedPdf);
                if (extracted != null && !extracted.trim().isEmpty()) {
                    resumeText = extracted;
                }
                // Save to uploads directory
                java.io.File uploads = new java.io.File("uploads");
                if (!uploads.exists()) uploads = new java.io.File("../uploads");
                if (uploads.exists() && uploads.isDirectory()) {
                    String cleanName = System.currentTimeMillis() + "_" + resumeFilename.replaceAll("[^a-zA-Z0-9._-]", "_");
                    java.io.File dest = new java.io.File(uploads, cleanName);
                    java.nio.file.Files.write(dest.toPath(), decodedPdf);
                    resumeFilename = cleanName;
                }
            } catch (Exception e) {
                System.err.println("[ApplicationController] Base64 PDF decode error: " + e.getMessage());
            }
        }

        // Fallback: check candidate's profile resume file or profile details
        if (resumeText == null || resumeText.trim().isEmpty()) {
            com.aijobscreening.model.User userProfile = userDao.findById(session.getUserId());
            if (userProfile != null) {
                if (userProfile.getResumeFile() != null && !userProfile.getResumeFile().isEmpty()) {
                    java.io.File uploads = new java.io.File("uploads");
                    if (!uploads.exists()) uploads = new java.io.File("../uploads");
                    java.io.File existingPdf = new java.io.File(uploads, userProfile.getResumeFile());
                    if (existingPdf.exists()) {
                        resumeText = com.aijobscreening.util.PdfUtil.extractText(existingPdf);
                        resumeFilename = userProfile.getResumeFile();
                    }
                }
                if (resumeText == null || resumeText.trim().isEmpty()) {
                    StringBuilder sb = new StringBuilder();
                    sb.append("Candidate: ").append(userProfile.getName()).append("\n");
                    if (userProfile.getHeadline() != null) sb.append("Headline: ").append(userProfile.getHeadline()).append("\n");
                    if (userProfile.getSkills() != null) sb.append("Skills: ").append(userProfile.getSkills()).append("\n");
                    if (userProfile.getBio() != null) sb.append("Bio: ").append(userProfile.getBio()).append("\n");
                    if (userProfile.getEducation() != null) sb.append("Education: ").append(userProfile.getEducation()).append("\n");
                    resumeText = sb.toString().trim();
                }
            }
        }

        if (resumeText == null || resumeText.trim().isEmpty()) {
            HttpResponseUtil.sendErrorResponse(exchange, 400, "Resume text or PDF upload is required for screening.");
            return;
        }

        String jobTitle = (String) job.get("title");
        String jobDesc = (String) job.get("description");
        String requiredSkills = (String) job.get("required_skills");
        String experience = (String) job.get("experience");

        // 1. AI Resume Screening
        GeminiService.ScreeningResult aiResult = geminiService.screenResume(
                resumeText, jobTitle, jobDesc, requiredSkills, experience
        );

        // 2. Save Application
        long applicationId = appDao.createApplication(
                jobId, session.getUserId(), name, email, resumeFilename, resumeText,
                aiResult.getStatus(), aiResult.getMatchedSkillsReason()
        );

        if (applicationId <= 0) {
            HttpResponseUtil.sendErrorResponse(exchange, 500, "Failed to save application record.");
            return;
        }

        // 3. Security Audit Log
        userDao.recordAuditLog(session.getUserId(), "JOB_APPLICATION_SUBMITTED", "Job ID: " + jobId);

        // 4. Generate Career Intelligence Report
        try {
            List<String> companies = jobDao.getDistinctCompanies();
            String ciReport = ciService.generateCareerReport(resumeText, jobTitle, jobDesc, requiredSkills, companies);
            ciDao.saveReport(applicationId, ciReport);
        } catch (Exception e) {
            System.err.println("[ApplicationController] Career intelligence generation error: " + e.getMessage());
        }

        String res = "{"
                + "\"status\":\"success\","
                + "\"application_id\":" + applicationId + ","
                + "\"decision\":\"" + escape(aiResult.getStatus()) + "\","
                + "\"is_shortlisted\":" + "Shortlisted".equalsIgnoreCase(aiResult.getStatus()) + ","
                + "\"reason\":\"" + escape(aiResult.getMatchedSkillsReason()) + "\","
                + "\"message\":\"Application submitted successfully!\""
                + "}";

        HttpResponseUtil.sendJsonResponse(exchange, 201, res);
    }

    private void handleMyApplications(HttpExchange exchange) throws IOException, SQLException {
        UserSession session = SessionManager.authenticate(exchange);
        if (session == null || !"freelancer".equalsIgnoreCase(session.getRole())) {
            HttpResponseUtil.sendErrorResponse(exchange, 403, "Forbidden: Only freelancers can view their applications.");
            return;
        }

        List<Map<String, Object>> apps = appDao.getApplicationsByFreelancer(session.getUserId());
        StringBuilder sb = new StringBuilder();
        sb.append("{\"status\":\"success\",\"count\":").append(apps.size()).append(",\"applications\":[");

        for (int i = 0; i < apps.size(); i++) {
            Map<String, Object> a = apps.get(i);
            if (i > 0) sb.append(",");
            sb.append("{")
              .append("\"id\":").append(a.get("id")).append(",")
              .append("\"job_id\":").append(a.get("job_id")).append(",")
              .append("\"job_title\":\"").append(escape((String) a.get("job_title"))).append("\",")
              .append("\"company_name\":\"").append(escape((String) a.get("company_name"))).append("\",")
              .append("\"status\":\"").append(escape((String) a.get("status"))).append("\",")
              .append("\"matched_skills\":\"").append(escape((String) a.get("matched_skills"))).append("\",")
              .append("\"created_at\":\"").append(a.get("created_at")).append("\"")
              .append("}");
        }
        sb.append("]}");

        HttpResponseUtil.sendJsonResponse(exchange, 200, sb.toString());
    }

    private void handleGetApplication(HttpExchange exchange, String path) throws IOException, SQLException {
        String idStr = path.substring(path.lastIndexOf('/') + 1);
        long appId = Long.parseLong(idStr);

        Map<String, Object> app = appDao.getApplicationById(appId);
        if (app == null) {
            HttpResponseUtil.sendErrorResponse(exchange, 404, "Application with ID " + appId + " not found.");
            return;
        }

        StringBuilder sb = new StringBuilder("{");
        sb.append("\"status\":\"success\",\"application\":{");
        boolean first = true;
        for (Map.Entry<String, Object> e : app.entrySet()) {
            if (!first) sb.append(",");
            first = false;
            sb.append("\"").append(e.getKey()).append("\":");
            Object v = e.getValue();
            if (v == null) sb.append("null");
            else if (v instanceof Number || v instanceof Boolean) sb.append(v);
            else sb.append("\"").append(escape(v.toString())).append("\"");
        }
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
