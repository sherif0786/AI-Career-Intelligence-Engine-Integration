package com.aijobscreening.ai;

import java.io.IOException;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * High-level business service for all AI operations in the Career Intelligence Engine.
 * 
 * Features:
 * 1. Semantic Resume Screening (matches ai_screening.py)
 * 2. Career Intelligence Report Generation (matches career_intelligence.py)
 * 3. Tailored Interview Question Generation (matches app.py)
 * 4. Safe connectivity health checks (matches verify_gemini.py)
 * 5. Automatic fallback handling if Gemini is unreachable or unconfigured
 */
public class GeminiService {

    private final GeminiClient geminiClient;

    public GeminiService() {
        this.geminiClient = new GeminiClient();
    }

    /**
     * Non-destructive connectivity verification test.
     * Identical to verify_gemini.py.
     * 
     * @return Verification status and model response.
     * @throws IOException If API communication fails.
     */
    public String verifyConnection() throws IOException, InterruptedException {
        String testPrompt = "Say 'Gemini API is fully operational and active!'";
        return geminiClient.generateContent(testPrompt);
    }

    /**
     * Evaluates a candidate resume semantically against job criteria.
     * Uses the exact prompt and output format from ai_screening.py.
     * 
     * @param resumeText Extracted text content of the candidate's PDF resume.
     * @param jobTitle Target position title.
     * @param jobDesc Detailed job description.
     * @param requiredSkills Comma-separated list of required skills.
     * @param experience Experience requirements.
     * @return ScreeningResult containing status ("Shortlisted" or "Application Rejected") and explanation reason.
     */
    public ScreeningResult screenResume(String resumeText, String jobTitle, String jobDesc, String requiredSkills, String experience) {
        if (!GeminiConfig.isConfigured()) {
            return fallbackKeywordScreening(resumeText, requiredSkills, "GEMINI_API_KEY is not configured (Keyword Fallback).");
        }

        if (resumeText == null || resumeText.trim().isEmpty()) {
            return new ScreeningResult("Application Rejected", "The resume file is empty or could not be read.");
        }

        String prompt = "You are an expert recruitment system. Analyze the candidate's resume against the job criteria using semantic understanding.\n"
                + "Understand the meaning of skills, experience, and projects rather than checking exact keywords (e.g., if the job requires Python, a resume mentioning Django or FastAPI is relevant. If the job requires frontend, React/Vue is relevant).\n\n"
                + "JOB DETAILS:\n"
                + "- Title: " + (jobTitle != null ? jobTitle : "Not specified") + "\n"
                + "- Required Skills: " + (requiredSkills != null ? requiredSkills : "Not specified") + "\n"
                + "- Experience Required: " + (experience != null ? experience : "Not specified") + "\n"
                + "- Description: " + (jobDesc != null ? jobDesc : "Not specified") + "\n\n"
                + "CANDIDATE RESUME CONTENT:\n"
                + resumeText + "\n\n"
                + "Determine if the candidate should be Shortlisted or Rejected.\n"
                + "You must return your output exactly in the following format (including the prefixes 'Decision:' and 'Reason:'):\n\n"
                + "Decision: <Shortlisted or Rejected>\n"
                + "Reason: <One professional sentence explaining the alignment or gap>\n\n"
                + "Remember: Output ONLY the Decision and Reason lines. Do not add formatting like markdown code blocks, intro, or outro text.";

        try {
            String response = geminiClient.generateContent(prompt);
            return parseScreeningResponse(response);
        } catch (Exception e) {
            System.err.println("[GeminiService] AI screening call failed: " + e.getMessage() + ". Using keyword fallback.");
            return fallbackKeywordScreening(resumeText, requiredSkills, "AI evaluation unavailable (" + e.getMessage() + ").");
        }
    }

    /**
     * Parses the 'Decision:' and 'Reason:' lines from Gemini's output matching ai_screening.py.
     */
    private ScreeningResult parseScreeningResponse(String responseText) {
        Pattern decisionPattern = Pattern.compile("Decision:\\s*(Shortlisted|Rejected)", Pattern.CASE_INSENSITIVE);
        Pattern reasonPattern = Pattern.compile("Reason:\\s*(.+)", Pattern.CASE_INSENSITIVE);

        Matcher decisionMatcher = decisionPattern.matcher(responseText);
        Matcher reasonMatcher = reasonPattern.matcher(responseText);

        String status;
        if (decisionMatcher.find()) {
            String val = decisionMatcher.group(1).trim().toLowerCase();
            status = "shortlisted".equals(val) ? "Shortlisted" : "Application Rejected";
        } else {
            status = responseText.toLowerCase().contains("shortlisted") ? "Shortlisted" : "Application Rejected";
        }

        String reason;
        if (reasonMatcher.find()) {
            reason = reasonMatcher.group(1).trim();
        } else {
            reason = responseText.replace("\n", " ").trim();
            if (reason.length() > 250) {
                reason = reason.substring(0, 250);
            }
            if (reason.isEmpty()) {
                reason = "Candidate profile reviewed by AI.";
            }
        }

        return new ScreeningResult(status, reason);
    }

    /**
     * Legacy keyword matching fallback identical to _keyword_score_resume in ai_screening.py.
     * Counts required skills present in the resume. Shortlists if >= 75%.
     */
    private ScreeningResult fallbackKeywordScreening(String resumeText, String requiredSkillsStr, String note) {
        if (requiredSkillsStr == null || requiredSkillsStr.trim().isEmpty()) {
            return new ScreeningResult("Shortlisted", "No skills required (Keyword Fallback).");
        }

        String[] skills = requiredSkillsStr.split(",");
        int total = 0;
        int matched = 0;
        String lowerResume = (resumeText != null ? resumeText : "").toLowerCase();

        for (String skill : skills) {
            String s = skill.trim().toLowerCase();
            if (!s.isEmpty()) {
                total++;
                if (lowerResume.contains(s)) {
                    matched++;
                }
            }
        }

        if (total == 0) {
            return new ScreeningResult("Shortlisted", "No skills required (Keyword Fallback).");
        }

        double percentage = ((double) matched / total) * 100.0;
        String status = percentage >= 75.0 ? "Shortlisted" : "Application Rejected";
        String details = "Matched " + matched + "/" + total + " skills (" + (int) percentage + "%). " + note;

        return new ScreeningResult(status, details);
    }

    /**
     * Immutable result DTO for resume screening decisions.
     */
    public static class ScreeningResult {
        private final String status;
        private final String matchedSkillsReason;

        public ScreeningResult(String status, String matchedSkillsReason) {
            this.status = status;
            this.matchedSkillsReason = matchedSkillsReason;
        }

        public String getStatus() { return status; }
        public String getMatchedSkillsReason() { return matchedSkillsReason; }

        @Override
        public String toString() {
            return "ScreeningResult{status='" + status + "', reason='" + matchedSkillsReason + "'}";
        }
    }
}
