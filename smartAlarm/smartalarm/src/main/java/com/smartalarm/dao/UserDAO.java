
package com.smartalarm.dao;

import com.smartalarm.database.MongoDBConnection;
import com.smartalarm.model.User;
import com.smartalarm.security.PasswordUtil;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.ReturnDocument;

import org.bson.Document;

import java.time.LocalDateTime;
import java.util.Optional;

public class UserDAO {

    private final MongoCollection<Document> users;
    private final MongoCollection<Document> counters;

    public UserDAO() {

        users = MongoDBConnection
                .getDatabase()
                .getCollection("users");

        counters = MongoDBConnection
                .getDatabase()
                .getCollection("counters");

        // Prevent duplicate usernames.
        users.createIndex(
                new Document("username", 1),
                new IndexOptions().unique(true)
        );

        // Prevent duplicate user IDs.
        users.createIndex(
                new Document("userId", 1),
                new IndexOptions().unique(true)
        );
    }

    // Generate a unique user ID.
    private int generateUserId() {

        Document result = counters.findOneAndUpdate(
                Filters.eq("_id", "userId"),
                new Document("$inc", new Document("sequence", 1)),
                new com.mongodb.client.model.FindOneAndUpdateOptions()
                        .upsert(true)
                        .returnDocument(ReturnDocument.AFTER)
        );

        return result.getInteger("sequence");
    }

    // REGISTER USER
    public boolean registerUser(
            String fullName,
            String username,
            String password) {

        fullName = fullName.trim();
        username = username.trim().toLowerCase();

        if (fullName.isEmpty()
                || username.isEmpty()
                || password == null
                || password.isEmpty()) {

            throw new IllegalArgumentException(
                    "All registration fields are required."
            );
        }

        if (findByUsername(username).isPresent()) {
            return false;
        }

        String passwordHash =
                PasswordUtil.hashPassword(password);

        int userId = generateUserId();

        LocalDateTime createdAt = LocalDateTime.now();

        Document userDocument = new Document()
                .append("userId", userId)
                .append("fullName", fullName)
                .append("username", username)
                .append("passwordHash", passwordHash)
                .append("createdAt", createdAt.toString());

        try {

            users.insertOne(userDocument);

            System.out.println(
                    "User registered successfully: " + username
            );

            return true;

        } catch (com.mongodb.MongoWriteException e) {

            // Handles a duplicate username if two registrations
            // happen at nearly the same time.
            if (e.getError().getCategory()
                    == com.mongodb.ErrorCategory.DUPLICATE_KEY) {
                return false;
            }

            throw e;
        }
    }

    // FIND USER BY USERNAME
    public Optional<User> findByUsername(String username) {

        Document document = users.find(
                Filters.eq(
                        "username",
                        username.trim().toLowerCase()
                )
        ).first();

        if (document == null) {
            return Optional.empty();
        }

        return Optional.of(convertToUser(document));
    }

    // LOGIN
    public Optional<User> login(
            String username,
            String password) {

        if (username == null
                || password == null
                || username.trim().isEmpty()
                || password.isEmpty()) {

            return Optional.empty();
        }

        Optional<User> userOptional =
                findByUsername(username);

        if (userOptional.isEmpty()) {
            return Optional.empty();
        }

        User user = userOptional.get();

        boolean passwordCorrect =
                PasswordUtil.verifyPassword(
                        password,
                        user.getPasswordHash()
                );

        if (!passwordCorrect) {
            return Optional.empty();
        }

        return Optional.of(user);
    }

    // CONVERT MONGODB DOCUMENT INTO USER
    private User convertToUser(Document document) {

        return new User(
                document.getInteger("userId"),
                document.getString("fullName"),
                document.getString("username"),
                document.getString("passwordHash"),
                LocalDateTime.parse(
                        document.getString("createdAt")
                )
        );
    }
}
