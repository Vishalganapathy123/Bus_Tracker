package config;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoDatabase;

public class DBConnection {
    private static final String CONNECTION_STRING = "mongodb://192.168.1.171:27017";
    private static final String DATABASE_NAME = "bus_tracking_db";

    private static MongoClient mongoClient = null;
    private static MongoDatabase database = null;

    public static synchronized MongoDatabase getDatabase() {
        if (database == null) {
            mongoClient = MongoClients.create(CONNECTION_STRING);
            database = mongoClient.getDatabase(DATABASE_NAME);
            System.out.println("[DB] Successfully connected to MongoDB: " + DATABASE_NAME);
        }
        return database;
    }

    public static void close() {
        if (mongoClient != null) {
            mongoClient.close();
            System.out.println("[DB] MongoDB connection closed.");
        }
    }
}