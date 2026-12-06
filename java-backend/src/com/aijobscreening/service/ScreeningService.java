package com.aijobscreening.service;

import com.aijobscreening.ai.GeminiConfig;
import com.aijobscreening.ai.GeminiService;
import com.aijobscreening.database.ScreeningDao;
import com.aijobscreening.model.ScreeningEvaluation;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;

/**
 * Service managing semantic resume evaluation and candidate screening results.
 */
public class ScreeningService {

    private final ScreeningDao screeningDao;
    private final GeminiService geminiService;

    public ScreeningService() {
        this.screeningDao = new ScreeningDao();
        this.geminiService = new GeminiService();
    }

    public ScreeningService(ScreeningDao screeningDao, GeminiService geminiService) {
        this.screeningDao = screeningDao;
        this.geminiService = geminiService;
    }

    /**
     * Performs AI screening on resume text against job criteria.
     * 
     * @param jobId Target job ID.
     * @param resumeText Extracted text content of candidate resume.
     * @param applicationId Optional application ID to update in SQLite.
     * @param userId Requesting user ID for audit logging.
     * @return ScreeningEvaluation containing decision, rationale, and metadata.
     * @throws IllegalArgumentException if job does not exist or input is invalid.
     * @throws SQLException if database update fails.
     */
    public ScreeningEvaluation evaluateResume(long jobId, String resumeText, Long applicationId, Long userId)
            throws IllegalArgumentException, SQLException {

        if (resumeText == null || resumeText.trim().isEmpty()) {
            throw new IllegalArgumentException("Resume text cannot be empty.");
        }

        Map<String, Object> job = screeningDao.getJobCriteria(jobId);
        if (job == null) {
            throw new IllegalArgumentException("Job with ID " + jobId + " not found.");
        }

        String jobTitle = (String) job.get("title");
        String jobDesc = (String) job.get("description");
        String requiredSkills = (String) job.get("required_skills");
        String experience = (String) job.get("experience");
        String companyName = (String) job.get("company_name");

        // Execute semantic evaluation via Gemini 3.8 Flash (with automatic keyword fallback)
        GeminiService.ScreeningResult aiResult = geminiService.screenResume(
                resumeText, jobTitle, jobDesc, requiredSkills, experience
        );

        String provider = GeminiConfig.isConfigured() ? "Gemini AI (Semantic)" : "Keyword Fallback";
        boolean isShortlisted = "Shortlisted".equalsIgnoreCase(aiResult.getStatus());

        // Update SQLite applications table if applicationId is provided
        if (applicationId != null && applicationId > 0) {
            screeningDao.updateApplicationScreening(applicationId, aiResult.getStatus(), aiResult.getMatchedSkillsReason());
        }

        // Log audit trail
        screeningDao.recordAuditLog(
                userId,
                "CANDIDATE_SCREENED",
                "Job ID: " + jobId + ", Decision: " + aiResult.getStatus() + ", Provider: " + provider
        );

        ScreeningEvaluation evaluation = new ScreeningEvaluation(
                jobId, applicationId, jobTitle, companyName,
                aiResult.getStatus(), isShortlisted, aiResult.getMatchedSkillsReason(), provider
        );

        return evaluation;
    }

    /**
     * Retrieves screening results for an application, enforcing privacy rules.
     */
    public Map<String, Object> getScreeningResult(long applicationId, Long requestingUserId)
            throws SQLException, SecurityException {

        Map<String, Object> result = screeningDao.getScreeningResult(applicationId);
        if (result == null) {
            return null;
        }

        // Authorization check: Only applicant, job client, or admin can access
        if (requestingUserId != null && requestingUserId > 0) {
            long freelancerId = ((Number) result.get("freelancer_id")).longValue();
            long clientId = ((Number) result.get("client_id")).longValue();

            if (requestingUserId != freelancerId && requestingUserId != clientId) {
                throw new SecurityException("Unauthorized access to application screening result.");
            }
        }

        return result;
    }

    /**
     * Retrieves shortlisted candidates for a job (client dashboard).
     */
    public List<Map<String, Object>> getShortlistedCandidates(long jobId, Long clientId) throws SQLException {
        return screeningDao.getShortlistedCandidates(jobId, clientId);
    }
}
