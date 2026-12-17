
package com.smartalarm.database;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoDatabase;
import com.mongodb.MongoException;
import org.bson.Document;

public class MongoDBConnection {

    private static final String CONNECTION_STRING =
            "mongodb://localhost:27017";

    private static final String DATABASE_NAME = "smartalarm";

    private static final MongoClient mongoClient =
            MongoClients.create(CONNECTION_STRING);

    // Return the database
    public static MongoDatabase getDatabase() {
        return mongoClient.getDatabase(DATABASE_NAME);
    }

    // Close the connection when the application exits
    public static void closeConnection() {
        mongoClient.close();
    }

    // Test the connection
    public static void main(String[] args) {

        try {
            MongoDatabase database = getDatabase();

            database.runCommand(new Document("ping", 1));

            System.out.println("================================");
            System.out.println("MONGODB CONNECTION SUCCESSFUL!");
            System.out.println("Database: " + DATABASE_NAME);
            System.out.println("Server: localhost:27017");
            System.out.println("================================");

        } catch (MongoException e) {

            System.err.println("MONGODB CONNECTION FAILED!");
            System.err.println(e.getMessage());

        } finally {
            closeConnection();
        }
    }
}
