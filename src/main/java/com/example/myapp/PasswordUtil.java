package com.example.myapp;



import org.mindrot.jbcrypt.BCrypt;

public class PasswordUtil {

    /**
     * Generates a secure BCrypt hash from a plain text password.
     */
    public static String hashPassword(String plainTextPassword) {
        return BCrypt.hashpw(plainTextPassword, BCrypt.gensalt(12));
    }

    /**
     * Verifies if the plain text password matches the stored database hash.
     */
    public static boolean checkPassword(String plainTextPassword, String hashedPassword) {
        try {
            return BCrypt.checkpw(plainTextPassword, hashedPassword);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
