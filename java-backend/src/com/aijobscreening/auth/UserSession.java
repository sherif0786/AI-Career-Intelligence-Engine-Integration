package com.aijobscreening.auth;

/**
 * In-memory representation of an authenticated user session.
 */
public class UserSession {

    private final String token;
    private final long userId;
    private final String username;
    private final String role;
    private final String name;
    private final String companyName;
    private final long createdAt;

    public UserSession(String token, long userId, String username, String role, String name, String companyName) {
        this.token = token;
        this.userId = userId;
        this.username = username;
        this.role = role;
        this.name = name != null ? name : "";
        this.companyName = companyName != null ? companyName : "";
        this.createdAt = System.currentTimeMillis();
    }

    public String getToken() { return token; }
    public long getUserId() { return userId; }
    public String getUsername() { return username; }
    public String getRole() { return role; }
    public String getName() { return name; }
    public String getCompanyName() { return companyName; }
    public long getCreatedAt() { return createdAt; }

    public boolean isExpired(long maxAgeMillis) {
        return (System.currentTimeMillis() - createdAt) > maxAgeMillis;
    }
}
