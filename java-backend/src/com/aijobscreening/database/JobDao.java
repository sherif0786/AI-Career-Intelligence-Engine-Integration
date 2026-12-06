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
 * Data Access Object for Job listings in SQLite 'jobs' table.
 */
public class JobDao {

    public List<Map<String, Object>> getAllJobs(String companyFilter) throws SQLException {
        String sql = "SELECT * FROM jobs";
        if (companyFilter != null && !companyFilter.trim().isEmpty()) {
            sql += " WHERE company_name LIKE ? ORDER BY created_at DESC";
        } else {
            sql += " ORDER BY created_at DESC";
        }

        List<Map<String, Object>> list = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            if (companyFilter != null && !companyFilter.trim().isEmpty()) {
                stmt.setString(1, "%" + companyFilter.trim() + "%");
            }
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    public Map<String, Object> getJobById(long id) throws SQLException {
        String sql = "SELECT * FROM jobs WHERE id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setLong(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        }
        return null;
    }

    public List<Map<String, Object>> getJobsByClientId(long clientId) throws SQLException {
        String sql = "SELECT * FROM jobs WHERE client_id = ? ORDER BY created_at DESC";
        List<Map<String, Object>> list = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setLong(1, clientId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    public long createJob(long clientId, String companyName, String title, String description,
                          String requiredSkills, String experience, String budget) throws SQLException {
        String sql = "INSERT INTO jobs (client_id, company_name, title, description, required_skills, experience, budget) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setLong(1, clientId);
            stmt.setString(2, companyName != null ? companyName : "");
            stmt.setString(3, title);
            stmt.setString(4, description);
            stmt.setString(5, requiredSkills);
            stmt.setString(6, experience != null ? experience : "Any Exp");
            stmt.setString(7, budget != null ? budget : "Negotiable");
            stmt.executeUpdate();

            try (ResultSet rs = stmt.getGeneratedKeys()) {
                if (rs.next()) {
                    return rs.getLong(1);
                }
            }
        }
        return -1;
    }

    public List<String> getDistinctCompanies() throws SQLException {
        String sql = "SELECT DISTINCT company_name FROM jobs WHERE company_name IS NOT NULL AND company_name != '' ORDER BY company_name";
        List<String> companies = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                companies.add(rs.getString("company_name"));
            }
        }
        return companies;
    }

    private Map<String, Object> mapRow(ResultSet rs) throws SQLException {
        Map<String, Object> map = new HashMap<>();
        map.put("id", rs.getLong("id"));
        map.put("client_id", rs.getLong("client_id"));
        map.put("company_name", rs.getString("company_name"));
        map.put("title", rs.getString("title"));
        map.put("description", rs.getString("description"));
        map.put("required_skills", rs.getString("required_skills"));
        map.put("experience", rs.getString("experience"));
        map.put("budget", rs.getString("budget"));
        map.put("created_at", rs.getString("created_at"));
        return map;
    }
}
