package com.jamraft.util;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Database connection utility
 */
public class DatabaseUtil {

    private static String DB_URL;
    private static String DB_USER;
    private static String DB_PASSWORD;

    static {
        try {
            // Load database configuration from properties file
            Properties props = new Properties();
            InputStream input = DatabaseUtil.class.getClassLoader().getResourceAsStream("database.properties");

            if (input == null) {
                System.err.println("ERROR: database.properties file not found in classpath!");
                System.err.println("Using default values...");
                // Fallback to defaults
                DB_URL = "jdbc:mysql://localhost:3306/jamraft_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
                DB_USER = "root";
                DB_PASSWORD = "";
            } else {
                props.load(input);
                DB_URL = props.getProperty("db.url", "jdbc:mysql://localhost:3306/jamraft_db");
                DB_USER = props.getProperty("db.user", "root");
                DB_PASSWORD = props.getProperty("db.password", "");
                input.close();

                System.out.println("✓ Database configuration loaded from database.properties");
                System.out.println("  - URL: " + DB_URL);
                System.out.println("  - User: " + DB_USER);
                System.out.println("  - Password: " + (DB_PASSWORD.isEmpty() ? "(empty)" : "***"));
            }

            // Load MySQL JDBC Driver
            Class.forName("com.mysql.cj.jdbc.Driver");
            System.out.println("✓ MySQL JDBC Driver loaded successfully");

        } catch (ClassNotFoundException e) {
            throw new RuntimeException("MySQL JDBC Driver not found", e);
        } catch (IOException e) {
            System.err.println("ERROR loading database.properties: " + e.getMessage());
            e.printStackTrace();
            // Use defaults on error
            DB_URL = "jdbc:mysql://localhost:3306/jamraft_db";
            DB_USER = "root";
            DB_PASSWORD = "";
        }
    }

    public static Connection getConnection() throws SQLException {
        try {
            return DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);
        } catch (SQLException e) {
            System.err.println("ERROR: Failed to connect to database");
            System.err.println("  - URL: " + DB_URL);
            System.err.println("  - User: " + DB_USER);
            System.err.println("  - Error: " + e.getMessage());
            System.err.println("\nPlease check:");
            System.err.println("  1. MySQL is running");
            System.err.println("  2. Database 'jamraft_db' exists");
            System.err.println("  3. Credentials in database.properties are correct");
            throw e;
        }
    }

    private DatabaseUtil() {
        // Utility class
    }
}
