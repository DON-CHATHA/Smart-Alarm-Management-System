
package com.smartalarm.session;

import com.smartalarm.model.User;

public class UserSession {

    private static User currentUser;

    private UserSession() {
        // Prevent creating instances.
    }

    public static void login(User user) {
        currentUser = user;
    }

    public static User getCurrentUser() {
        return currentUser;
    }

    public static boolean isLoggedIn() {
        return currentUser != null;
    }

    public static int getCurrentUserId() {

        if (currentUser == null) {
            throw new IllegalStateException(
                    "No user is currently logged in."
            );
        }

        return currentUser.getUserId();
    }

    public static void logout() {
        currentUser = null;
    }
}
