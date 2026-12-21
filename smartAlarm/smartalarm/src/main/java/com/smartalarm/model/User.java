
package com.smartalarm.model;

import java.time.LocalDateTime;

public class User {

    private final int userId;
    private final String fullName;
    private final String username;
    private final String passwordHash;
    private final LocalDateTime createdAt;

    public User(
            int userId,
            String fullName,
            String username,
            String passwordHash,
            LocalDateTime createdAt) {

        this.userId = userId;
        this.fullName = fullName;
        this.username = username;
        this.passwordHash = passwordHash;
        this.createdAt = createdAt;
    }

    public int getUserId() {
        return userId;
    }

    public String getFullName() {
        return fullName;
    }

    public String getUsername() {
        return username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
