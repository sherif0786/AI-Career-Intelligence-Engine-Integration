package com.aijobscreening.database;

import com.aijobscreening.model.User;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Map;

/**
 * Data Access Object for User operations on SQLite 'users' table.
 */
public class UserDao {

    public User findByUsername(String username) throws SQLException {
        String sql = "SELECT * FROM users WHERE username = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, username);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapRowToUser(rs);
                }
            }
        }
        return null;
    }

    public User findById(long id) throws SQLException {
        String sql = "SELECT * FROM users WHERE id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setLong(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapRowToUser(rs);
                }
            }
        }
        return null;
    }

    public long createUser(String username, String hashedPassword, String role, String companyName, String name) throws SQLException {
        String sql = "INSERT INTO users (username, password, role, company_name, name) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setString(1, username);
            stmt.setString(2, hashedPassword);
            stmt.setString(3, role);
            stmt.setString(4, companyName != null ? companyName : "");
            stmt.setString(5, name != null ? name : "");
            stmt.executeUpdate();

            try (ResultSet rs = stmt.getGeneratedKeys()) {
                if (rs.next()) {
                    return rs.getLong(1);
                }
            }
        }
        return -1;
    }

    public boolean updateProfile(long id, Map<String, String> fields) throws SQLException {
        String sql = "UPDATE users SET name = ?, company_name = ?, headline = ?, bio = ?, phone = ?, "
                   + "location = ?, skills = ?, education = ?, experience = ?, projects = ?, "
                   + "certifications = ?, achievements = ?, languages = ?, social_links = ?, career_preferences = ? "
                   + "WHERE id = ?";

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, fields.getOrDefault("name", ""));
            stmt.setString(2, fields.getOrDefault("company_name", ""));
            stmt.setString(3, fields.getOrDefault("headline", ""));
            stmt.setString(4, fields.getOrDefault("bio", ""));
            stmt.setString(5, fields.getOrDefault("phone", ""));
            stmt.setString(6, fields.getOrDefault("location", ""));
            stmt.setString(7, fields.getOrDefault("skills", ""));
            stmt.setString(8, fields.getOrDefault("education", ""));
            stmt.setString(9, fields.getOrDefault("experience", ""));
            stmt.setString(10, fields.getOrDefault("projects", ""));
            stmt.setString(11, fields.getOrDefault("certifications", ""));
            stmt.setString(12, fields.getOrDefault("achievements", ""));
            stmt.setString(13, fields.getOrDefault("languages", ""));
            stmt.setString(14, fields.getOrDefault("social_links", ""));
            stmt.setString(15, fields.getOrDefault("career_preferences", ""));
            stmt.setLong(16, id);

            return stmt.executeUpdate() > 0;
        }
    }

    public boolean updateResumeFile(long id, String filename) throws SQLException {
        String sql = "UPDATE users SET resume_file = ? WHERE id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, filename);
            stmt.setLong(2, id);
            return stmt.executeUpdate() > 0;
        }
    }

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
            System.err.println("[UserDao] Audit log error: " + e.getMessage());
        }
    }

    private User mapRowToUser(ResultSet rs) throws SQLException {
        User u = new User();
        u.setId(rs.getLong("id"));
        u.setUsername(rs.getString("username"));
        u.setPassword(rs.getString("password"));
        u.setRole(rs.getString("role"));
        u.setCompanyName(rs.getString("company_name"));
        u.setName(rs.getString("name"));
        u.setHeadline(rs.getString("headline"));
        u.setBio(rs.getString("bio"));
        u.setPhone(rs.getString("phone"));
        u.setLocation(rs.getString("location"));
        u.setSkills(rs.getString("skills"));
        u.setEducation(rs.getString("education"));
        u.setExperience(rs.getString("experience"));
        u.setProjects(rs.getString("projects"));
        u.setCertifications(rs.getString("certifications"));
        u.setAchievements(rs.getString("achievements"));
        u.setLanguages(rs.getString("languages"));
        u.setSocialLinks(rs.getString("social_links"));
        u.setCareerPreferences(rs.getString("career_preferences"));
        u.setResumeFile(rs.getString("resume_file"));
        u.setCreatedAt(rs.getString("created_at"));
        return u;
    }
}
