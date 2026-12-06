package com.aijobscreening.database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Data Access Object for Career Intelligence reports in SQLite 'career_intelligence' table.
 */
public class CareerIntelligenceDao {

    public boolean saveReport(long applicationId, String reportJson) throws SQLException {
        String sql = "INSERT OR REPLACE INTO career_intelligence (application_id, report_json) VALUES (?, ?)";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setLong(1, applicationId);
            stmt.setString(2, reportJson);
            return stmt.executeUpdate() > 0;
        }
    }

    public String getReportByApplicationId(long applicationId) throws SQLException {
        String sql = "SELECT report_json FROM career_intelligence WHERE application_id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setLong(1, applicationId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getString("report_json");
                }
            }
        }
        return null;
    }

    public List<Map<String, Object>> getReportsByFreelancerId(long freelancerId) throws SQLException {
        String sql = "SELECT ci.id as report_id, ci.application_id, ci.report_json, ci.created_at, "
                   + "a.status, a.name as candidate_name, a.created_at as app_date, "
                   + "j.id as job_id, j.title as job_title, j.company_name "
                   + "FROM career_intelligence ci "
                   + "JOIN applications a ON ci.application_id = a.id "
                   + "JOIN jobs j ON a.job_id = j.id "
                   + "WHERE a.freelancer_id = ? "
                   + "ORDER BY ci.created_at DESC";

        List<Map<String, Object>> list = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setLong(1, freelancerId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> map = new HashMap<>();
                    map.put("report_id", rs.getLong("report_id"));
                    map.put("application_id", rs.getLong("application_id"));
                    map.put("report_json", rs.getString("report_json"));
                    map.put("created_at", rs.getString("created_at"));
                    map.put("status", rs.getString("status"));
                    map.put("candidate_name", rs.getString("candidate_name"));
                    map.put("app_date", rs.getString("app_date"));
                    map.put("job_id", rs.getLong("job_id"));
                    map.put("job_title", rs.getString("job_title"));
                    map.put("company_name", rs.getString("company_name"));
                    list.add(map);
                }
            }
        }
        return list;
    }
}
