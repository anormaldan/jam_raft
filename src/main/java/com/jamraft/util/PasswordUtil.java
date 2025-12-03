package com.jamraft.util;

import org.mindrot.jbcrypt.BCrypt;

/**
 * Password hashing utility using BCrypt
 */
public class PasswordUtil {

    private static final int WORK_FACTOR = 12;

    /**
     * Hash a plain text password
     */
    public static String hashPassword(String plainPassword) {
        return BCrypt.hashpw(plainPassword, BCrypt.gensalt(WORK_FACTOR));
    }

    /**
     * Verify a plain text password against a hashed password
     */
    public static boolean verifyPassword(String plainPassword, String hashedPassword) {
        try {
            return BCrypt.checkpw(plainPassword, hashedPassword);
        } catch (Exception e) {
            return false;
        }
    }

    private PasswordUtil() {
        // Utility class
    }
}
