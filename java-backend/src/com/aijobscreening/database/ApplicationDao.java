package com.aijobscreening.database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Data Access Object for job applications in SQLite 'applications' table.
 */
public class ApplicationDao {

    public long createApplication(long jobId, long freelancerId, String name, String email,
                                  String resumeFilename, String resumeText, String status,
                                  String matchedSkills) throws SQLException {
        String sql = "INSERT INTO applications (job_id, freelancer_id, name, email, resume_filename, resume_text, status, matched_skills) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setLong(1, jobId);
            stmt.setLong(2, freelancerId);
            stmt.setString(3, name);
            stmt.setString(4, email);
            stmt.setString(5, resumeFilename != null ? resumeFilename : "");
            stmt.setString(6, resumeText != null ? resumeText : "");
            stmt.setString(7, status != null ? status : "Applied");
            stmt.setString(8, matchedSkills != null ? matchedSkills : "");
            stmt.executeUpdate();

            try (ResultSet rs = stmt.getGeneratedKeys()) {
                if (rs.next()) {
                    return rs.getLong(1);
                }
            }
        }
        return -1;
    }

    public List<Map<String, Object>> getApplicationsByFreelancer(long freelancerId) throws SQLException {
        String sql = "SELECT a.id, a.job_id, a.freelancer_id, a.status, a.matched_skills, a.created_at, "
                   + "j.title as job_title, j.company_name "
                   + "FROM applications a "
                   + "JOIN jobs j ON a.job_id = j.id "
                   + "WHERE a.freelancer_id = ? "
                   + "ORDER BY a.created_at DESC";

        List<Map<String, Object>> list = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setLong(1, freelancerId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> map = new HashMap<>();
                    map.put("id", rs.getLong("id"));
                    map.put("job_id", rs.getLong("job_id"));
                    map.put("freelancer_id", rs.getLong("freelancer_id"));
                    map.put("status", rs.getString("status"));
                    map.put("matched_skills", rs.getString("matched_skills"));
                    map.put("created_at", rs.getString("created_at"));
                    map.put("job_title", rs.getString("job_title"));
                    map.put("company_name", rs.getString("company_name"));
                    list.add(map);
                }
            }
        }
        return list;
    }

    public Map<String, Object> getApplicationById(long id) throws SQLException {
        String sql = "SELECT a.*, j.title as job_title, j.company_name, j.description as job_desc, j.required_skills, j.experience as job_experience "
                   + "FROM applications a "
                   + "JOIN jobs j ON a.job_id = j.id "
                   + "WHERE a.id = ?";

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setLong(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    Map<String, Object> map = new HashMap<>();
                    map.put("id", rs.getLong("id"));
                    map.put("job_id", rs.getLong("job_id"));
                    map.put("freelancer_id", rs.getLong("freelancer_id"));
                    map.put("name", rs.getString("name"));
                    map.put("email", rs.getString("email"));
                    map.put("resume_filename", rs.getString("resume_filename"));
                    map.put("resume_text", rs.getString("resume_text"));
                    map.put("status", rs.getString("status"));
                    map.put("matched_skills", rs.getString("matched_skills"));
                    map.put("created_at", rs.getString("created_at"));
                    map.put("job_title", rs.getString("job_title"));
                    map.put("company_name", rs.getString("company_name"));
                    map.put("job_desc", rs.getString("job_desc"));
                    map.put("required_skills", rs.getString("required_skills"));
                    map.put("job_experience", rs.getString("job_experience"));
                    return map;
                }
            }
        }
        return null;
    }

    public boolean hasApplied(long jobId, long freelancerId) throws SQLException {
        String sql = "SELECT 1 FROM applications WHERE job_id = ? AND freelancer_id = ? LIMIT 1";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setLong(1, jobId);
            stmt.setLong(2, freelancerId);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next();
            }
        }
    }
}
