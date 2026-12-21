
package com.smartalarm.security;

import org.mindrot.jbcrypt.BCrypt;

public class PasswordUtil {

    // Convert a plain password into a secure BCrypt hash.
    public static String hashPassword(String password) {

        return BCrypt.hashpw(
                password,
                BCrypt.gensalt(12)
        );
    }

    // Check whether the entered password matches the stored hash.
    public static boolean verifyPassword(
            String password,
            String storedHash) {

        if (password == null || storedHash == null) {
            return false;
        }

        try {
            return BCrypt.checkpw(password, storedHash);

        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
