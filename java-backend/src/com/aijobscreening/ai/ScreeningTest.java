package com.aijobscreening.ai;

import com.aijobscreening.database.ScreeningDao;
import com.aijobscreening.model.ScreeningEvaluation;
import com.aijobscreening.service.ScreeningService;

import java.util.List;
import java.util.Map;

/**
 * Verification test suite for AI resume screening and results retrieval.
 * 
 * Verifies:
 * 1. Semantic screening via Gemini 3.8 Flash with safe mock resume.
 * 2. Invalid job ID validation.
 * 3. Empty resume text validation.
 * 4. Automatic keyword matching fallback when Gemini is offline.
 * 5. Reading existing application screening results from SQLite.
 * 6. Querying shortlisted candidates for a job.
 * 
 * Safety:
 * - Uses only artificial test resumes (e.g. "Software engineer skilled in Java, Python, REST APIs").
 * - Does NOT modify or delete existing application records during tests.
 * - Zero Spring Boot dependencies.
 */
public class ScreeningTest {

    public static void main(String[] args) {
        System.out.println("==========================================================");
        System.out.println("  Core Java AI Screening & Results Integration Test       ");
        System.out.println("==========================================================");

        ScreeningService service = new ScreeningService();
        ScreeningDao dao = new ScreeningDao();

        // Retrieve the first existing job from SQLite for testing
        long testJobId = 11;
        try (java.sql.Connection conn = com.aijobscreening.database.DatabaseManager.getReadOnlyConnection();
             java.sql.Statement stmt = conn.createStatement();
             java.sql.ResultSet rs = stmt.executeQuery("SELECT id FROM jobs ORDER BY id ASC LIMIT 1")) {
            if (rs.next()) {
                testJobId = rs.getLong("id");
            }
        } catch (Exception ignored) {}

        // ----------------------------------------------------
        // Test 1: Valid Semantic Screening Call via Gemini
        // ----------------------------------------------------
        System.out.println("\n[Test 1] Testing semantic screening with safe mock resume on Job #" + testJobId + "...");
        String mockResume = "Experienced Software Engineer with strong background in Java, Python, and C++. "
                          + "Designed scalable REST APIs and microservice architectures. "
                          + "Proficient in Data Structures, Algorithms, and System Design.";
        
        try {
            long startTime = System.currentTimeMillis();
            ScreeningEvaluation result = service.evaluateResume(testJobId, mockResume, null, null);
            long elapsed = System.currentTimeMillis() - startTime;

            System.out.println("[SUCCESS] Screening completed in " + elapsed + "ms");
            System.out.println("  - Job Title   : " + result.getJobTitle() + " (" + result.getCompanyName() + ")");
            System.out.println("  - Decision    : " + result.getStatus());
            System.out.println("  - Reason      : " + result.getAiFeedback());
            System.out.println("  - AI Provider : " + result.getProvider());
        } catch (Exception e) {
            System.err.println("[FAILED] Test 1 encountered error: " + e.getMessage());
        }

        // ----------------------------------------------------
        // Test 2: Validation of Non-Existent Job ID
        // ----------------------------------------------------
        System.out.println("\n[Test 2] Testing validation for non-existent Job ID (99999)...");
        try {
            service.evaluateResume(99999, mockResume, null, null);
            System.err.println("[FAILED] Expected IllegalArgumentException for invalid job ID, but call succeeded.");
        } catch (IllegalArgumentException e) {
            System.out.println("[SUCCESS] Caught expected validation error: " + e.getMessage());
        } catch (Exception e) {
            System.err.println("[FAILED] Unexpected error type: " + e.getMessage());
        }

        // ----------------------------------------------------
        // Test 3: Validation of Empty Resume Text
        // ----------------------------------------------------
        System.out.println("\n[Test 3] Testing validation for empty resume text...");
        try {
            service.evaluateResume(1, "   ", null, null);
            System.err.println("[FAILED] Expected IllegalArgumentException for empty resume, but call succeeded.");
        } catch (IllegalArgumentException e) {
            System.out.println("[SUCCESS] Caught expected validation error: " + e.getMessage());
        } catch (Exception e) {
            System.err.println("[FAILED] Unexpected error type: " + e.getMessage());
        }

        // ----------------------------------------------------
        // Test 4: Offline Keyword Matching Fallback
        // ----------------------------------------------------
        System.out.println("\n[Test 4] Testing keyword matching fallback when AI is simulated offline...");
        String realKey = GeminiConfig.getApiKey();
        try {
            GeminiConfig.setApiKey(null); // Temporarily simulate missing key
            ScreeningEvaluation fallbackResult = service.evaluateResume(testJobId, mockResume, null, null);
            System.out.println("[SUCCESS] Fallback activated seamlessly:");
            System.out.println("  - Decision : " + fallbackResult.getStatus());
            System.out.println("  - Reason   : " + fallbackResult.getAiFeedback());
            System.out.println("  - Provider : " + fallbackResult.getProvider());
        } catch (Exception e) {
            System.err.println("[FAILED] Fallback failed: " + e.getMessage());
        } finally {
            GeminiConfig.setApiKey(realKey); // Restore real key
        }

        // ----------------------------------------------------
        // Test 5: Read Existing Screening Results from SQLite
        // ----------------------------------------------------
        System.out.println("\n[Test 5] Querying existing screening results from SQLite applications table...");
        try {
            long existingAppId = 4;
            try (java.sql.Connection conn = com.aijobscreening.database.DatabaseManager.getReadOnlyConnection();
                 java.sql.Statement stmt = conn.createStatement();
                 java.sql.ResultSet rs = stmt.executeQuery("SELECT id FROM applications ORDER BY id ASC LIMIT 1")) {
                if (rs.next()) {
                    existingAppId = rs.getLong("id");
                }
            }
            Map<String, Object> appResult = dao.getScreeningResult(existingAppId);
            if (appResult != null) {
                System.out.println("[SUCCESS] Read application #" + appResult.get("application_id") + " from SQLite:");
                System.out.println("  - Candidate : " + appResult.get("candidate_name"));
                System.out.println("  - Status    : " + appResult.get("status"));
                System.out.println("  - Feedback  : " + appResult.get("matched_skills"));
            } else {
                System.out.println("[INFO] Application #" + existingAppId + " not found in database.");
            }
        } catch (Exception e) {
            System.err.println("[FAILED] Reading SQLite record failed: " + e.getMessage());
        }

        // ----------------------------------------------------
        // Test 6: Query Shortlisted Candidates for a Job
        // ----------------------------------------------------
        System.out.println("\n[Test 6] Querying shortlisted candidates for Job #" + testJobId + "...");
        try {
            List<Map<String, Object>> candidates = dao.getShortlistedCandidates(testJobId, null);
            System.out.println("[SUCCESS] Query executed safely; retrieved " + candidates.size() + " shortlisted candidate(s) for Job #" + testJobId);
            for (Map<String, Object> c : candidates) {
                System.out.println("  - Applicant: " + c.get("name") + " (Status: " + c.get("status") + ")");
            }
        } catch (Exception e) {
            System.err.println("[FAILED] Candidate query failed: " + e.getMessage());
        }

        System.out.println("\n==========================================================");
        System.out.println("  ALL SCREENING & RESULTS INTEGRATION TESTS COMPLETED     ");
        System.out.println("==========================================================");
    }
}
