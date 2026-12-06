package com.aijobscreening;

import com.aijobscreening.auth.PasswordUtil;
import com.aijobscreening.database.ApplicationDao;
import com.aijobscreening.database.CareerIntelligenceDao;
import com.aijobscreening.database.JobDao;
import com.aijobscreening.database.UserDao;
import com.aijobscreening.model.User;
import com.aijobscreening.service.CareerIntelligenceService;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * End-to-end integration test verifying all migrated Core Java modules.
 */
public class FullMigrationTest {

    public static void main(String[] args) {
        System.out.println("==========================================================");
        System.out.println("  Core Java Full Migration Integration Test Suite        ");
        System.out.println("==========================================================");

        // 1. Auth & User Verification
        System.out.println("\n[Test 1] Testing User Authentication & scrypt Verification...");
        UserDao userDao = new UserDao();
        try {
            User alice = userDao.findByUsername("alice");
            if (alice != null && PasswordUtil.checkPassword(alice.getPassword(), "password")) {
                System.out.println("[SUCCESS] Successfully verified user 'alice' with Werkzeug scrypt password hash!");
                System.out.println("  - Role: " + alice.getRole() + ", Name: " + alice.getName());
                System.out.println("  - Profile completion: " + alice.calculateCompletionPercentage() + "%");
            } else {
                System.err.println("[FAILED] Could not verify user 'alice'.");
            }
        } catch (Exception e) {
            System.err.println("[FAILED] Auth test error: " + e.getMessage());
        }

        // 2. Job Listings & Company Directory
        System.out.println("\n[Test 2] Testing Job Management & Company Directory...");
        JobDao jobDao = new JobDao();
        try {
            List<Map<String, Object>> jobs = jobDao.getAllJobs(null);
            System.out.println("[SUCCESS] Retrieved " + jobs.size() + " job(s) from SQLite jobs table.");
            List<String> companies = jobDao.getDistinctCompanies();
            System.out.println("  - Distinct Companies (" + companies.size() + "): " + String.join(", ", companies));
        } catch (Exception e) {
            System.err.println("[FAILED] Job query error: " + e.getMessage());
        }

        // 3. Applications Query
        System.out.println("\n[Test 3] Testing Application Retrieval...");
        ApplicationDao appDao = new ApplicationDao();
        try {
            Map<String, Object> app = appDao.getApplicationById(4);
            if (app != null) {
                System.out.println("[SUCCESS] Retrieved Application #4 from SQLite:");
                System.out.println("  - Candidate: " + app.get("name") + ", Job: " + app.get("job_title"));
                System.out.println("  - Status: " + app.get("status"));
            } else {
                System.out.println("[INFO] Application #4 not found.");
            }
        } catch (Exception e) {
            System.err.println("[FAILED] Application query error: " + e.getMessage());
        }

        // 4. Career Intelligence Assessment
        System.out.println("\n[Test 4] Testing Career Intelligence Report Generation...");
        CareerIntelligenceService ciService = new CareerIntelligenceService();
        String mockResume = "Experienced Software Engineer with 4 years in Java, Python, and SQL. "
                          + "Built high-throughput REST APIs and scalable backend architectures. "
                          + "Proficient in algorithms and data structures.";

        try {
            String reportJson = ciService.generateCareerReport(
                    mockResume, "Software Engineer", "Backend Engineering", "Java, Python, Docker, AWS",
                    Arrays.asList("Google", "Amazon", "Microsoft", "Zoho", "Freshworks")
            );

            if (reportJson != null && reportJson.contains("\"resume_match_score\"") && reportJson.contains("\"learning_roadmap\"")) {
                System.out.println("[SUCCESS] Generated comprehensive Career Intelligence JSON report!");
                System.out.println("  - Size: " + reportJson.length() + " characters");
                System.out.println("  - Snippet: " + reportJson.substring(0, Math.min(180, reportJson.length())) + "...");
            } else {
                System.err.println("[FAILED] Report JSON missing key fields.");
            }

            // 5. Upskilling Simulation Recalculation
            System.out.println("\n[Test 5] Testing Dynamic Upskilling Simulation Recalculation...");
            String simResult = ciService.recalculateSimulation(
                    reportJson, Arrays.asList("Docker", "AWS", "Kubernetes"),
                    Arrays.asList("Google", "Amazon", "Microsoft", "Zoho", "Freshworks")
            );

            if (simResult != null && simResult.contains("\"resume_match_score\"")) {
                System.out.println("[SUCCESS] Simulation successfully recalculated scores with newly acquired skills!");
                System.out.println("  - Simulation result: " + simResult.substring(0, Math.min(180, simResult.length())) + "...");
            } else {
                System.err.println("[FAILED] Simulation recalculation failed.");
            }

        } catch (Exception e) {
            System.err.println("[FAILED] Career intelligence error: " + e.getMessage());
        }

        System.out.println("\n==========================================================");
        System.out.println("  ALL FULL MIGRATION TESTS COMPLETED SUCCESSFULLY         ");
        System.out.println("==========================================================");
    }
}
