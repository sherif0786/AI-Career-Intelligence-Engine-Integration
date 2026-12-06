package com.aijobscreening.database;

import com.aijobscreening.model.ScreeningEvaluation;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Data Access Object for AI resume screening results and job criteria retrieval.
 * Uses standard JDBC PreparedStatement with try-with-resources.
 */
public class ScreeningDao {

    /**
     * Retrieves job screening criteria from SQLite jobs table.
     */
    public Map<String, Object> getJobCriteria(long jobId) throws SQLException {
        String sql = "SELECT id, title, description, required_skills, experience, company_name, client_id FROM jobs WHERE id = ?";
        try (Connection conn = DatabaseManager.getReadOnlyConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setLong(1, jobId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    Map<String, Object> job = new HashMap<>();
                    job.put("id", rs.getLong("id"));
                    job.put("title", rs.getString("title"));
                    job.put("description", rs.getString("description"));
                    job.put("required_skills", rs.getString("required_skills"));
                    job.put("experience", rs.getString("experience"));
                    job.put("company_name", rs.getString("company_name"));
                    job.put("client_id", rs.getLong("client_id"));
                    return job;
                }
            }
        }
        return null;
    }

    /**
     * Updates an application with the screening decision and AI rationale.
     * Matches the Flask logic in app.py.
     */
    public boolean updateApplicationScreening(long applicationId, String status, String matchedSkills) throws SQLException {
        String sql = "UPDATE applications SET status = ?, matched_skills = ? WHERE id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, status);
            stmt.setString(2, matchedSkills);
            stmt.setLong(3, applicationId);
            return stmt.executeUpdate() > 0;
        }
    }

    /**
     * Retrieves screening results for a specific application record.
     */
    public Map<String, Object> getScreeningResult(long applicationId) throws SQLException {
        String sql = "SELECT a.id, a.job_id, a.freelancer_id, a.name, a.email, a.status, a.matched_skills, a.created_at, "
                   + "j.title as job_title, j.company_name, j.client_id "
                   + "FROM applications a "
                   + "JOIN jobs j ON a.job_id = j.id "
                   + "WHERE a.id = ?";

        try (Connection conn = DatabaseManager.getReadOnlyConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setLong(1, applicationId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    Map<String, Object> result = new HashMap<>();
                    result.put("application_id", rs.getLong("id"));
                    result.put("job_id", rs.getLong("job_id"));
                    result.put("freelancer_id", rs.getLong("freelancer_id"));
                    result.put("client_id", rs.getLong("client_id"));
                    result.put("candidate_name", rs.getString("name"));
                    result.put("candidate_email", rs.getString("email"));
                    result.put("status", rs.getString("status"));
                    result.put("matched_skills", rs.getString("matched_skills"));
                    result.put("job_title", rs.getString("job_title"));
                    result.put("company_name", rs.getString("company_name"));
                    result.put("created_at", rs.getString("created_at"));
                    return result;
                }
            }
        }
        return null;
    }

    /**
     * Retrieves shortlisted candidates for a job, verifying client ownership.
     */
    public List<Map<String, Object>> getShortlistedCandidates(long jobId, Long clientId) throws SQLException {
        // If clientId is provided, verify client owns the job
        if (clientId != null && clientId > 0) {
            String verifySql = "SELECT client_id FROM jobs WHERE id = ?";
            try (Connection conn = DatabaseManager.getReadOnlyConnection();
                 PreparedStatement vStmt = conn.prepareStatement(verifySql)) {
                vStmt.setLong(1, jobId);
                try (ResultSet vRs = vStmt.executeQuery()) {
                    if (!vRs.next() || vRs.getLong("client_id") != clientId) {
                        return null; // Unauthorized or job not found
                    }
                }
            }
        }

        String sql = "SELECT id, freelancer_id, name, email, resume_filename, matched_skills, status, created_at "
                   + "FROM applications "
                   + "WHERE job_id = ? AND status = 'Shortlisted' "
                   + "ORDER BY created_at DESC";

        List<Map<String, Object>> candidates = new ArrayList<>();
        try (Connection conn = DatabaseManager.getReadOnlyConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setLong(1, jobId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> candidate = new HashMap<>();
                    candidate.put("id", rs.getLong("id"));
                    candidate.put("freelancer_id", rs.getLong("freelancer_id"));
                    candidate.put("name", rs.getString("name"));
                    candidate.put("email", rs.getString("email"));
                    candidate.put("resume_filename", rs.getString("resume_filename"));
                    candidate.put("matched_skills", rs.getString("matched_skills"));
                    candidate.put("status", rs.getString("status"));
                    candidate.put("created_at", rs.getString("created_at"));
                    candidates.add(candidate);
                }
            }
        }
        return candidates;
    }

    /**
     * Records security and workflow audit events.
     */
    public void recordAuditLog(Long userId, String action, String details) {
        String sql = "INSERT INTO audit_logs (user_id, action, details) VALUES (?, ?, ?)";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            if (userId != null) {
                stmt.setLong(1, userId);
            } else {
                stmt.setNull(1, java.sql.Types.INTEGER);
            }
            stmt.setString(2, action);
            stmt.setString(3, details);
            stmt.executeUpdate();
        } catch (SQLException e) {
            System.err.println("[ScreeningDao] Failed to log audit event: " + e.getMessage());
        }
    }
}
