package com.aijobscreening.controller;

import com.aijobscreening.auth.SessionManager;
import com.aijobscreening.auth.UserSession;
import com.aijobscreening.database.ApplicationDao;
import com.aijobscreening.database.CareerIntelligenceDao;
import com.aijobscreening.database.JobDao;
import com.aijobscreening.service.CareerIntelligenceService;
import com.aijobscreening.util.HttpResponseUtil;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.net.URI;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * REST Controller for Career Intelligence assessments and simulations:
 * - GET  /api/career/report/{applicationId}
 * - POST /api/career/simulate/{applicationId}
 * - POST /api/career/regenerate-questions/{applicationId}
 * - GET  /api/career/my-reports
 */
public class CareerIntelligenceController implements HttpHandler {

    private final CareerIntelligenceDao ciDao;
    private final ApplicationDao appDao;
    private final JobDao jobDao;
    private final CareerIntelligenceService ciService;

    public CareerIntelligenceController() {
        this.ciDao = new CareerIntelligenceDao();
        this.appDao = new ApplicationDao();
        this.jobDao = new JobDao();
        this.ciService = new CareerIntelligenceService();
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
            if ("GET".equalsIgnoreCase(method) && path.endsWith("/my-reports")) {
                handleMyReports(exchange);
            } else if ("GET".equalsIgnoreCase(method) && path.contains("/report/")) {
                handleGetReport(exchange, path);
            } else if ("POST".equalsIgnoreCase(method) && path.contains("/simulate/")) {
                handleSimulate(exchange, path);
            } else if ("POST".equalsIgnoreCase(method) && path.contains("/regenerate-questions/")) {
                handleRegenerateQuestions(exchange, path);
            } else {
                HttpResponseUtil.sendErrorResponse(exchange, 404, "Endpoint not found: " + path);
            }
        } catch (IllegalArgumentException e) {
            HttpResponseUtil.sendErrorResponse(exchange, 400, e.getMessage());
        } catch (SecurityException e) {
            HttpResponseUtil.sendErrorResponse(exchange, 403, e.getMessage());
        } catch (SQLException e) {
            System.err.println("[CareerIntelligenceController] Database error: " + e.getMessage());
            HttpResponseUtil.sendErrorResponse(exchange, 500, "Database error: " + e.getMessage());
        } catch (Exception e) {
            System.err.println("[CareerIntelligenceController] Server error: " + e.getMessage());
            HttpResponseUtil.sendErrorResponse(exchange, 500, "Internal server error: " + e.getMessage());
        }
    }

    private void handleGetReport(HttpExchange exchange, String path) throws IOException, SQLException {
        long appId = extractIdFromPath(path, "/report/");
        if (appId <= 0) {
            HttpResponseUtil.sendErrorResponse(exchange, 400, "Invalid application ID.");
            return;
        }

        Map<String, Object> app = appDao.getApplicationById(appId);
        if (app == null) {
            HttpResponseUtil.sendErrorResponse(exchange, 404, "Application with ID " + appId + " not found.");
            return;
        }

        String reportJson = ciDao.getReportByApplicationId(appId);
        if (reportJson == null || reportJson.trim().isEmpty()) {
            List<String> companies = jobDao.getDistinctCompanies();
            String resumeText = (String) app.get("resume_text");
            String jobTitle = (String) app.get("job_title");
            String jobDesc = (String) app.get("job_desc");
            String requiredSkills = (String) app.get("required_skills");

            reportJson = ciService.generateCareerReport(resumeText, jobTitle, jobDesc, requiredSkills, companies);
            ciDao.saveReport(appId, reportJson);
        }

        String response = "{"
                + "\"status\":\"success\","
                + "\"application_id\":" + appId + ","
                + "\"report\":" + reportJson + ","
                + "\"application\":{"
                + "\"candidate_name\":\"" + escape((String) app.get("name")) + "\","
                + "\"job_title\":\"" + escape((String) app.get("job_title")) + "\","
                + "\"company_name\":\"" + escape((String) app.get("company_name")) + "\","
                + "\"status\":\"" + escape((String) app.get("status")) + "\","
                + "\"created_at\":\"" + app.get("created_at") + "\""
                + "}}";

        HttpResponseUtil.sendJsonResponse(exchange, 200, response);
    }

    private void handleSimulate(HttpExchange exchange, String path) throws IOException, SQLException {
        long appId = extractIdFromPath(path, "/simulate/");
        if (appId <= 0) {
            HttpResponseUtil.sendErrorResponse(exchange, 400, "Invalid application ID.");
            return;
        }

        String reportJson = ciDao.getReportByApplicationId(appId);
        if (reportJson == null) {
            HttpResponseUtil.sendErrorResponse(exchange, 404, "Report not found for application ID " + appId);
            return;
        }

        String body = HttpResponseUtil.readRequestBody(exchange);
        List<String> simulatedSkills = extractStringArray(body, "simulated_skills");

        List<String> companies = jobDao.getDistinctCompanies();
        String simulatedJson = ciService.recalculateSimulation(reportJson, simulatedSkills, companies);

        HttpResponseUtil.sendJsonResponse(exchange, 200, simulatedJson);
    }

    private void handleRegenerateQuestions(HttpExchange exchange, String path) throws IOException, SQLException {
        long appId = extractIdFromPath(path, "/regenerate-questions/");
        if (appId <= 0) {
            HttpResponseUtil.sendErrorResponse(exchange, 400, "Invalid application ID.");
            return;
        }

        Map<String, Object> app = appDao.getApplicationById(appId);
        if (app == null) {
            HttpResponseUtil.sendErrorResponse(exchange, 404, "Application with ID " + appId + " not found.");
            return;
        }

        List<String> companies = jobDao.getDistinctCompanies();
        String fullReport = ciService.generateCareerReport(
                (String) app.get("resume_text"), (String) app.get("job_title"),
                (String) app.get("job_desc"), (String) app.get("required_skills"), companies
        );

        ciDao.saveReport(appId, fullReport);
        HttpResponseUtil.sendJsonResponse(exchange, 200, fullReport);
    }

    private void handleMyReports(HttpExchange exchange) throws IOException, SQLException {
        UserSession session = SessionManager.authenticate(exchange);
        if (session == null) {
            HttpResponseUtil.sendErrorResponse(exchange, 401, "Unauthorized: Please log in.");
            return;
        }

        List<Map<String, Object>> reports = ciDao.getReportsByFreelancerId(session.getUserId());
        StringBuilder sb = new StringBuilder();
        sb.append("{\"status\":\"success\",\"count\":").append(reports.size()).append(",\"reports\":[");

        for (int i = 0; i < reports.size(); i++) {
            Map<String, Object> r = reports.get(i);
            if (i > 0) sb.append(",");
            sb.append("{")
              .append("\"application_id\":").append(r.get("application_id")).append(",")
              .append("\"job_title\":\"").append(escape((String) r.get("job_title"))).append("\",")
              .append("\"company_name\":\"").append(escape((String) r.get("company_name"))).append("\",")
              .append("\"status\":\"").append(escape((String) r.get("status"))).append("\",")
              .append("\"app_date\":\"").append(r.get("app_date")).append("\",")
              .append("\"report\":").append(r.get("report_json"))
              .append("}");
        }
        sb.append("]}");

        HttpResponseUtil.sendJsonResponse(exchange, 200, sb.toString());
    }

    private long extractIdFromPath(String path, String prefix) {
        int idx = path.indexOf(prefix);
        if (idx == -1) return -1;
        String idStr = path.substring(idx + prefix.length());
        int slash = idStr.indexOf('/');
        if (slash != -1) idStr = idStr.substring(0, slash);
        try {
            return Long.parseLong(idStr.trim());
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private List<String> extractStringArray(String json, String key) {
        List<String> list = new ArrayList<>();
        Pattern p = Pattern.compile("\"" + Pattern.quote(key) + "\"\\s*:\\s*\\[(.*?)\\]", Pattern.DOTALL);
        Matcher m = p.matcher(json);
        if (m.find()) {
            Pattern sub = Pattern.compile("\"(.*?)\"");
            Matcher sm = sub.matcher(m.group(1));
            while (sm.find()) {
                list.add(sm.group(1).trim());
            }
        }
        return list;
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
