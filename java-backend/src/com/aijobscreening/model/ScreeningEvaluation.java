package com.aijobscreening.model;

/**
 * Data Transfer Object representing an AI screening evaluation request and result.
 */
public class ScreeningEvaluation {

    private long jobId;
    private Long applicationId;
    private String jobTitle;
    private String companyName;
    private String status;              // "Shortlisted" or "Application Rejected"
    private boolean isShortlisted;
    private String aiFeedback;          // Reason sentence explaining decision
    private String provider;            // "Gemini AI (Semantic)" or "Keyword Fallback"
    private String createdAt;

    public ScreeningEvaluation() {}

    public ScreeningEvaluation(long jobId, Long applicationId, String jobTitle, String companyName,
                               String status, boolean isShortlisted, String aiFeedback, String provider) {
        this.jobId = jobId;
        this.applicationId = applicationId;
        this.jobTitle = jobTitle;
        this.companyName = companyName;
        this.status = status;
        this.isShortlisted = isShortlisted;
        this.aiFeedback = aiFeedback;
        this.provider = provider;
    }

    public long getJobId() { return jobId; }
    public void setJobId(long jobId) { this.jobId = jobId; }

    public Long getApplicationId() { return applicationId; }
    public void setApplicationId(Long applicationId) { this.applicationId = applicationId; }

    public String getJobTitle() { return jobTitle; }
    public void setJobTitle(String jobTitle) { this.jobTitle = jobTitle; }

    public String getCompanyName() { return companyName; }
    public void setCompanyName(String companyName) { this.companyName = companyName; }

    public String getStatus() { return status; }
    public void setStatus(String status) {
        this.status = status;
        this.isShortlisted = "Shortlisted".equalsIgnoreCase(status);
    }

    public boolean isShortlisted() { return isShortlisted; }
    public void setShortlisted(boolean shortlisted) { isShortlisted = shortlisted; }

    public String getAiFeedback() { return aiFeedback; }
    public void setAiFeedback(String aiFeedback) { this.aiFeedback = aiFeedback; }

    public String getProvider() { return provider; }
    public void setProvider(String provider) { this.provider = provider; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }
}
