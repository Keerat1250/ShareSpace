package main.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * PasswordUtil
 * Cryptographic utility providing SHA-256 password hashing.
 * Avoids storing plaintext passwords in memory or the database.
 */
public class PasswordUtil {
    private static final String SALT = "ShareSpace@2026_UnivSalt#";

    /**
     * Hashes a plaintext password using SHA-256 with a project salt.
     *
     * @param password Plaintext password
     * @return Hexadecimal representation of the SHA-256 hash
     */
    public static String hashPassword(String password) {
        if (password == null) {
            return "";
        }
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            String salted = SALT + password;
            byte[] hashBytes = digest.digest(salted.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : hashBytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            // Fallback
            return Integer.toHexString(password.hashCode());
        }
    }

    /**
     * Verifies if a raw password matches the stored hash.
     *
     * @param rawPassword Plain text candidate password
     * @param storedHash Stored hex hash
     * @return true if candidate matches hash; false otherwise
     */
    public static boolean verify(String rawPassword, String storedHash) {
        if (rawPassword == null || storedHash == null) {
            return false;
        }
        return hashPassword(rawPassword).equalsIgnoreCase(storedHash);
    }
}
