
package com.smartalarm.database;

import com.mongodb.MongoException;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoDatabase;
import org.bson.Document;

public class MongoDBConnection {

    private static final String DATABASE_NAME = "smartalarm";

    private static final String CONNECTION_STRING =
            "mongodb://localhost:27017";

    private static final MongoClient mongoClient =
            MongoClients.create(CONNECTION_STRING);

    public static MongoDatabase getDatabase() {
        return mongoClient.getDatabase(DATABASE_NAME);
    }

    public static void testConnection() {

        try {

            getDatabase().runCommand(new Document("ping", 1));

            System.out.println("==============================");
            System.out.println("LOCAL MONGODB CONNECTION SUCCESSFUL!");
            System.out.println("Database: " + DATABASE_NAME);
            System.out.println("Server: localhost:27017");
            System.out.println("==============================");

        } catch (MongoException e) {

            System.err.println("MONGODB CONNECTION FAILED!");
            throw e;
        }
    }

    public static void closeConnection() {
        mongoClient.close();
    }
}
