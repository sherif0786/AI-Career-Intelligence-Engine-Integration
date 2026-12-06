package com.aijobscreening.auth;

import com.aijobscreening.database.UserDao;
import com.aijobscreening.model.User;

public class AuthTest {

    public static void main(String[] args) {
        System.out.println("==========================================================");
        System.out.println("  Core Java Authentication & Password Verification Test   ");
        System.out.println("==========================================================");

        // 1. Test Werkzeug scrypt compatibility
        System.out.println("\n[Test 1] Testing Werkzeug scrypt hash verification...");
        String sampleHash = "scrypt:32768:8:1$oyVFfSJw3H7HK43O$0e94c41914191e21ee29739968dd9d743d13487865d0f2cbb2aee21a571213a6b0f568cb38ebbf09410ff42021a6cefc9c39b99960d9a7235adb5a64e3b489d6";
        boolean valid = PasswordUtil.checkPassword(sampleHash, "password");
        boolean invalid = PasswordUtil.checkPassword(sampleHash, "wrong_password");
        if (valid && !invalid) {
            System.out.println("[SUCCESS] Werkzeug scrypt compatibility confirmed!");
        } else {
            System.err.println("[FAILED] Scrypt check mismatch: valid=" + valid + ", invalid=" + invalid);
        }

        // 2. Test Java-generated scrypt hash
        System.out.println("\n[Test 2] Testing Java scrypt hashing of new password...");
        String newHash = PasswordUtil.hashPassword("SuperSecret123!");
        boolean verifyNew = PasswordUtil.checkPassword(newHash, "SuperSecret123!");
        boolean verifyWrong = PasswordUtil.checkPassword(newHash, "WrongSecret");
        if (verifyNew && !verifyWrong) {
            System.out.println("[SUCCESS] Generated hash verified successfully: " + newHash.substring(0, 35) + "...");
        } else {
            System.err.println("[FAILED] New hash verification failed.");
        }

        // 3. Test existing user lookup from SQLite
        System.out.println("\n[Test 3] Testing user lookup from SQLite 'users' table...");
        UserDao dao = new UserDao();
        try {
            User testUser = dao.findByUsername("alice");
            if (testUser != null) {
                System.out.println("[SUCCESS] Found user in SQLite: " + testUser.getUsername() + " (role: " + testUser.getRole() + ")");
                boolean pwMatch = PasswordUtil.checkPassword(testUser.getPassword(), "password");
                System.out.println("  - Password 'password' verified: " + pwMatch);
            } else {
                System.out.println("[INFO] 'alice' user not found; querying first user...");
            }
        } catch (Exception e) {
            System.err.println("[FAILED] Error looking up user: " + e.getMessage());
        }

        // 4. Test Session Management
        System.out.println("\n[Test 4] Testing SessionManager token creation and retrieval...");
        UserSession s = SessionManager.createSession(99, "test_session_user", "freelancer", "Test Candidate", null);
        UserSession retrieved = SessionManager.getSession(s.getToken());
        if (retrieved != null && retrieved.getUserId() == 99) {
            System.out.println("[SUCCESS] Session successfully stored and retrieved for token: " + s.getToken());
        } else {
            System.err.println("[FAILED] Session lookup failed.");
        }

        System.out.println("\n==========================================================");
        System.out.println("  ALL AUTH & PASSWORD TESTS COMPLETED                     ");
        System.out.println("==========================================================");
    }
}
