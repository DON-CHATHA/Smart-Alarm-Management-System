
package com.smartalarm.service;

import com.smartalarm.dao.UserDAO;
import com.smartalarm.model.User;
import com.smartalarm.session.UserSession;

import java.util.Optional;

public class AuthenticationService {

    private final UserDAO userDAO;

    public AuthenticationService() {
        this.userDAO = new UserDAO();
    }

    // Register a new user
    public boolean register(
            String fullName,
            String username,
            String password) {

        // Validate empty fields
        if (fullName == null || fullName.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Full name is required.");
        }

        if (username == null || username.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Username is required.");
        }

        if (password == null || password.isEmpty()) {
            throw new IllegalArgumentException(
                    "Password is required.");
        }

        if (password.length() < 6) {
            throw new IllegalArgumentException(
                    "Password must contain at least 6 characters.");
        }

        // Save user through UserDAO
        return userDAO.registerUser(
                fullName,
                username,
                password);
    }

    // Authenticate an existing user
    public boolean login(String username, String password) {

        if (username == null || username.trim().isEmpty()
                || password == null || password.isEmpty()) {
            return false;
        }

        Optional<User> user = userDAO.login(
                username,
                password);

        if (user.isPresent()) {

            // Store authenticated user in session
            UserSession.login(user.get());

            return true;
        }

        return false;
    }

    // Logout current user
    public void logout() {
        UserSession.logout();
    }

    // Get currently logged-in user
    public User getCurrentUser() {
        return UserSession.getCurrentUser();
    }

    // Check whether a user is logged in
    public boolean isLoggedIn() {
        return UserSession.isLoggedIn();
    }
}
