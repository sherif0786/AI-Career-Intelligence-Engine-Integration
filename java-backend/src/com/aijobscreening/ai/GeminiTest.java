package com.aijobscreening.ai;

import java.io.IOException;

/**
 * Standalone verification test for the Core Java Gemini AI integration.
 * 
 * Verifies:
 * 1. API key configuration and masking.
 * 2. Successful live connectivity to Gemini 2.0 Flash via java.net.http.HttpClient.
 * 3. Proper error handling for invalid keys.
 * 4. Fallback keyword evaluation when the API key is unavailable.
 * 
 * Safety:
 * - Uses only the standard ping prompt ("Say 'Gemini API is fully operational and active!'").
 * - Does NOT send any user resumes, names, or sensitive information.
 * - Does NOT print or log the raw secret key.
 */
public class GeminiTest {

    public static void main(String[] args) {
        System.out.println("==========================================================");
        System.out.println("  Core Java Google Gemini AI Integration Test             ");
        System.out.println("==========================================================");

        // 1. Verify Configuration
        boolean configured = GeminiConfig.isConfigured();
        System.out.println("[Config] Target Model    : " + GeminiConfig.getModelName());
        System.out.println("[Config] Endpoint URL    : " + GeminiConfig.getApiEndpoint());
        System.out.println("[Config] Key Status      : " + (configured ? "FOUND (" + GeminiConfig.getMaskedKey() + ")" : "NOT CONFIGURED"));

        GeminiService service = new GeminiService();

        // 2. Test Live Ping Call (if key is configured)
        if (configured) {
            System.out.println("\n[Test 1] Testing live connection to Gemini 2.0 Flash...");
            try {
                long start = System.currentTimeMillis();
                String response = service.verifyConnection();
                long elapsed = System.currentTimeMillis() - start;

                System.out.println("[SUCCESS] Connection successful! (" + elapsed + "ms)");
                System.out.println("[Response] Gemini output: " + response.trim());
            } catch (Exception e) {
                System.err.println("[FAILED] Live connection failed: " + e.getMessage());
            }
        } else {
            System.out.println("\n[Test 1] Skipping live connection test: GEMINI_API_KEY is not configured.");
        }

        // 3. Test Invalid Key Error Handling
        System.out.println("\n[Test 2] Testing error handling with an invalid API key...");
        String realKey = GeminiConfig.getApiKey();
        try {
            GeminiConfig.setApiKey("INVALID_TEST_KEY_9999");
            GeminiClient testClient = new GeminiClient();
            testClient.generateContent("Test prompt");
            System.err.println("[FAILED] Expected authentication error but call succeeded.");
        } catch (IOException e) {
            System.out.println("[SUCCESS] Properly caught expected error: " + e.getMessage());
        } catch (Exception e) {
            System.out.println("[SUCCESS] Caught error: " + e.getMessage());
        } finally {
            // Restore actual configuration
            GeminiConfig.setApiKey(realKey);
        }

        // 4. Test Keyword Fallback (simulating offline mode)
        System.out.println("\n[Test 3] Testing screening fallback logic (offline / no API key)...");
        GeminiConfig.setApiKey(null);
        GeminiService.ScreeningResult fallbackResult = service.screenResume(
                "Sample resume with Python and Flask experience.",
                "Backend Engineer",
                "Job description",
                "Python, Flask, Docker, Kubernetes",
                "2+ years"
        );
        System.out.println("[Fallback Result] Status: " + fallbackResult.getStatus() + " | Reason: " + fallbackResult.getMatchedSkillsReason());
        // Restore actual configuration
        GeminiConfig.setApiKey(realKey);

        System.out.println("\n==========================================================");
        System.out.println("  ALL GEMINI INTEGRATION TESTS FINISHED                   ");
        System.out.println("==========================================================");
    }
}
