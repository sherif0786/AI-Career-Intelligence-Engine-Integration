package com.aijobscreening.auth;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;

/**
 * Pure Java Password Hashing & Verification Utility.
 * Fully compatible with Werkzeug 3.0 / Python scrypt hashes:
 * format: scrypt:32768:8:1$<salt>$<hash>
 */
public class PasswordUtil {

    private static final SecureRandom RANDOM = new SecureRandom();

    private static byte[] pbkdf2HmacSha256(byte[] P, byte[] S, int c, int dkLen) throws GeneralSecurityException {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(P, "HmacSHA256"));
        int hLen = 32;
        int l = (int) Math.ceil((double) dkLen / hLen);
        int r = dkLen - (l - 1) * hLen;
        byte[] T = new byte[dkLen];
        byte[] U = new byte[hLen];
        byte[] B = new byte[S.length + 4];
        System.arraycopy(S, 0, B, 0, S.length);

        for (int i = 1; i <= l; i++) {
            B[S.length] = (byte) ((i >> 24) & 0xff);
            B[S.length + 1] = (byte) ((i >> 16) & 0xff);
            B[S.length + 2] = (byte) ((i >> 8) & 0xff);
            B[S.length + 3] = (byte) (i & 0xff);

            mac.reset();
            mac.update(B);
            mac.doFinal(U, 0);
            System.arraycopy(U, 0, T, (i - 1) * hLen, (i == l ? r : hLen));

            for (int j = 1; j < c; j++) {
                mac.reset();
                mac.update(U);
                mac.doFinal(U, 0);
                for (int k = 0; k < (i == l ? r : hLen); k++) {
                    T[(i - 1) * hLen + k] ^= U[k];
                }
            }
        }
        return T;
    }

    private static void salsa20_8(int[] B) {
        int[] x = new int[16];
        System.arraycopy(B, 0, x, 0, 16);
        for (int i = 8; i > 0; i -= 2) {
            x[ 4] ^= Integer.rotateLeft(x[ 0] + x[12], 7);
            x[ 8] ^= Integer.rotateLeft(x[ 4] + x[ 0], 9);
            x[12] ^= Integer.rotateLeft(x[ 8] + x[ 4], 13);
            x[ 0] ^= Integer.rotateLeft(x[12] + x[ 8], 18);
            x[ 9] ^= Integer.rotateLeft(x[ 5] + x[ 1], 7);
            x[13] ^= Integer.rotateLeft(x[ 9] + x[ 5], 9);
            x[ 1] ^= Integer.rotateLeft(x[13] + x[ 9], 13);
            x[ 5] ^= Integer.rotateLeft(x[ 1] + x[13], 18);
            x[14] ^= Integer.rotateLeft(x[10] + x[ 6], 7);
            x[ 2] ^= Integer.rotateLeft(x[14] + x[10], 9);
            x[ 6] ^= Integer.rotateLeft(x[ 2] + x[14], 13);
            x[10] ^= Integer.rotateLeft(x[ 6] + x[ 2], 18);
            x[ 3] ^= Integer.rotateLeft(x[15] + x[11], 7);
            x[ 7] ^= Integer.rotateLeft(x[ 3] + x[15], 9);
            x[11] ^= Integer.rotateLeft(x[ 7] + x[ 3], 13);
            x[15] ^= Integer.rotateLeft(x[11] + x[ 7], 18);
            x[ 1] ^= Integer.rotateLeft(x[ 0] + x[ 3], 7);
            x[ 2] ^= Integer.rotateLeft(x[ 1] + x[ 0], 9);
            x[ 3] ^= Integer.rotateLeft(x[ 2] + x[ 1], 13);
            x[ 0] ^= Integer.rotateLeft(x[ 3] + x[ 2], 18);
            x[ 6] ^= Integer.rotateLeft(x[ 5] + x[ 4], 7);
            x[ 7] ^= Integer.rotateLeft(x[ 6] + x[ 5], 9);
            x[ 4] ^= Integer.rotateLeft(x[ 7] + x[ 6], 13);
            x[ 5] ^= Integer.rotateLeft(x[ 4] + x[ 7], 18);
            x[11] ^= Integer.rotateLeft(x[10] + x[ 9], 7);
            x[ 8] ^= Integer.rotateLeft(x[11] + x[10], 9);
            x[ 9] ^= Integer.rotateLeft(x[ 8] + x[11], 13);
            x[10] ^= Integer.rotateLeft(x[ 9] + x[ 8], 18);
            x[12] ^= Integer.rotateLeft(x[15] + x[14], 7);
            x[13] ^= Integer.rotateLeft(x[12] + x[15], 9);
            x[14] ^= Integer.rotateLeft(x[13] + x[12], 13);
            x[15] ^= Integer.rotateLeft(x[14] + x[13], 18);
        }
        for (int i = 0; i < 16; ++i) B[i] += x[i];
    }

    private static byte[] scrypt(byte[] passwd, byte[] salt, int N, int r, int p, int dkLen) throws GeneralSecurityException {
        byte[] B = pbkdf2HmacSha256(passwd, salt, 1, p * 128 * r);
        int B32 = 32 * r;
        int[] X = new int[B32];
        int[] Y = new int[B32];
        int[] Z = new int[16];
        int[][] V = new int[N][B32];

        for (int i = 0; i < p; i++) {
            int offset = i * 128 * r;
            for (int k = 0; k < B32; k++) {
                int bo = offset + k * 4;
                X[k] = (B[bo] & 0xff) | ((B[bo + 1] & 0xff) << 8) | ((B[bo + 2] & 0xff) << 16) | ((B[bo + 3] & 0xff) << 24);
            }
            for (int j = 0; j < N; j++) {
                System.arraycopy(X, 0, V[j], 0, B32);
                System.arraycopy(X, (2 * r - 1) * 16, Z, 0, 16);
                for (int b = 0; b < 2 * r; b++) {
                    for (int s = 0; s < 16; s++) Z[s] ^= X[b * 16 + s];
                    salsa20_8(Z);
                    System.arraycopy(Z, 0, Y, (b % 2 == 0 ? (b / 2) : (r + (b - 1) / 2)) * 16, 16);
                }
                System.arraycopy(Y, 0, X, 0, B32);
            }
            for (int j = 0; j < N; j++) {
                int k = (X[(2 * r - 1) * 16] & 0x7fffffff) % N;
                int[] Vk = V[k];
                for (int s = 0; s < B32; s++) X[s] ^= Vk[s];
                System.arraycopy(X, (2 * r - 1) * 16, Z, 0, 16);
                for (int b = 0; b < 2 * r; b++) {
                    for (int s = 0; s < 16; s++) Z[s] ^= X[b * 16 + s];
                    salsa20_8(Z);
                    System.arraycopy(Z, 0, Y, (b % 2 == 0 ? (b / 2) : (r + (b - 1) / 2)) * 16, 16);
                }
                System.arraycopy(Y, 0, X, 0, B32);
            }
            for (int k = 0; k < B32; k++) {
                int bo = offset + k * 4;
                B[bo] = (byte) (X[k] & 0xff);
                B[bo + 1] = (byte) ((X[k] >> 8) & 0xff);
                B[bo + 2] = (byte) ((X[k] >> 16) & 0xff);
                B[bo + 3] = (byte) ((X[k] >> 24) & 0xff);
            }
        }
        return pbkdf2HmacSha256(passwd, B, 1, dkLen);
    }

    /**
     * Verifies plain text password against Werkzeug scrypt hash.
     * @param hashStr e.g. "scrypt:32768:8:1$<salt>$<hash>"
     * @param password plain text candidate password
     * @return true if password matches hash
     */
    public static boolean checkPassword(String hashStr, String password) {
        if (hashStr == null || password == null) return false;
        try {
            String[] parts = hashStr.split("\\$");
            if (parts.length != 3) return false;
            String[] methodParts = parts[0].split(":");
            if (!"scrypt".equalsIgnoreCase(methodParts[0])) return false;
            int N = Integer.parseInt(methodParts[1]);
            int r = Integer.parseInt(methodParts[2]);
            int p = Integer.parseInt(methodParts[3]);
            byte[] salt = parts[1].getBytes(StandardCharsets.UTF_8);
            String expectedHex = parts[2];
            int dkLen = expectedHex.length() / 2;

            byte[] derived = scrypt(password.getBytes(StandardCharsets.UTF_8), salt, N, r, p, dkLen);
            StringBuilder sb = new StringBuilder();
            for (byte b : derived) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString().equalsIgnoreCase(expectedHex);
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Hashes password using scrypt in Werkzeug 3.0 format.
     */
    public static String hashPassword(String password) {
        try {
            int N = 32768;
            int r = 8;
            int p = 1;
            int dkLen = 64;

            byte[] saltBytes = new byte[16];
            RANDOM.nextBytes(saltBytes);
            String salt = bytesToHex(saltBytes);

            byte[] derived = scrypt(password.getBytes(StandardCharsets.UTF_8), salt.getBytes(StandardCharsets.UTF_8), N, r, p, dkLen);
            return "scrypt:" + N + ":" + r + ":" + p + "$" + salt + "$" + bytesToHex(derived);
        } catch (Exception e) {
            throw new RuntimeException("Failed to hash password: " + e.getMessage(), e);
        }
    }

    private static String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }
}
