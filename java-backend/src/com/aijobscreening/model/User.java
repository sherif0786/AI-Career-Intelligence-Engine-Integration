package com.aijobscreening.model;

import java.util.HashMap;
import java.util.Map;

/**
 * Data Model for User Account and Profile matching SQLite 'users' table.
 */
public class User {

    private long id;
    private String username;
    private String password;
    private String role;
    private String companyName;
    private String name;
    private String headline;
    private String bio;
    private String phone;
    private String location;
    private String skills;
    private String education;
    private String experience;
    private String projects;
    private String certifications;
    private String achievements;
    private String languages;
    private String socialLinks;
    private String careerPreferences;
    private String resumeFile;
    private String createdAt;

    public User() {}

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }

    public String getCompanyName() { return companyName; }
    public void setCompanyName(String companyName) { this.companyName = companyName; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getHeadline() { return headline; }
    public void setHeadline(String headline) { this.headline = headline; }

    public String getBio() { return bio; }
    public void setBio(String bio) { this.bio = bio; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }

    public String getSkills() { return skills; }
    public void setSkills(String skills) { this.skills = skills; }

    public String getEducation() { return education; }
    public void setEducation(String education) { this.education = education; }

    public String getExperience() { return experience; }
    public void setExperience(String experience) { this.experience = experience; }

    public String getProjects() { return projects; }
    public void setProjects(String projects) { this.projects = projects; }

    public String getCertifications() { return certifications; }
    public void setCertifications(String certifications) { this.certifications = certifications; }

    public String getAchievements() { return achievements; }
    public void setAchievements(String achievements) { this.achievements = achievements; }

    public String getLanguages() { return languages; }
    public void setLanguages(String languages) { this.languages = languages; }

    public String getSocialLinks() { return socialLinks; }
    public void setSocialLinks(String socialLinks) { this.socialLinks = socialLinks; }

    public String getCareerPreferences() { return careerPreferences; }
    public void setCareerPreferences(String careerPreferences) { this.careerPreferences = careerPreferences; }

    public String getResumeFile() { return resumeFile; }
    public void setResumeFile(String resumeFile) { this.resumeFile = resumeFile; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }

    /**
     * Calculates profile completion percentage matching Flask profile() route.
     */
    public int calculateCompletionPercentage() {
        String[] fields = {
            name, headline, bio, phone, location, skills,
            education, experience, projects, certifications,
            achievements, languages, socialLinks, careerPreferences, resumeFile
        };
        int filled = 0;
        for (String f : fields) {
            if (f != null && !f.trim().isEmpty()) {
                filled++;
            }
        }
        return (int) Math.round((filled * 100.0) / fields.length);
    }

    public Map<String, Object> toMap(boolean includePassword) {
        Map<String, Object> map = new HashMap<>();
        map.put("id", id);
        map.put("username", username);
        if (includePassword) map.put("password", password);
        map.put("role", role);
        map.put("company_name", companyName != null ? companyName : "");
        map.put("name", name != null ? name : "");
        map.put("headline", headline != null ? headline : "");
        map.put("bio", bio != null ? bio : "");
        map.put("phone", phone != null ? phone : "");
        map.put("location", location != null ? location : "");
        map.put("skills", skills != null ? skills : "");
        map.put("education", education != null ? education : "");
        map.put("experience", experience != null ? experience : "");
        map.put("projects", projects != null ? projects : "");
        map.put("certifications", certifications != null ? certifications : "");
        map.put("achievements", achievements != null ? achievements : "");
        map.put("languages", languages != null ? languages : "");
        map.put("social_links", socialLinks != null ? socialLinks : "");
        map.put("career_preferences", careerPreferences != null ? careerPreferences : "");
        map.put("resume_file", resumeFile != null ? resumeFile : "");
        map.put("created_at", createdAt != null ? createdAt : "");
        map.put("completion_percentage", calculateCompletionPercentage());
        return map;
    }
}
