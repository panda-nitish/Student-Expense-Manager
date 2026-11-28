package com.expensetracker.db;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Opens the SQLite database connection and creates the folder/table on first run.
 */
public final class Database {

    private static final String APP_FOLDER_NAME = ".student-expense-tracker";
    private static final String DB_FILE_NAME = "expenses.db";

    /**
     * Prevents creating utility objects.
     */
    private Database() {
    }

    /**
     * Returns the path to the app's data folder in the user's home directory.
     */
    public static Path getAppFolder() {
        return Paths.get(System.getProperty("user.home"), APP_FOLDER_NAME);
    }

    /**
     * Returns the full path to the SQLite database file.
     */
    public static Path getDatabasePath() {
        return getAppFolder().resolve(DB_FILE_NAME);
    }

    /**
     * Builds the JDBC URL for the SQLite database file.
     */
    public static String getJdbcUrl() {
        return "jdbc:sqlite:" + getDatabasePath().toString();
    }

    /**
     * Opens a new connection to the SQLite database.
     */
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(getJdbcUrl());
    }

    /**
     * Creates the data folder and the expenses table if they do not exist.
     */
    public static void initialize() throws SQLException, IOException {
        Files.createDirectories(getAppFolder());
        try (Connection connection = getConnection();
             Statement statement = connection.createStatement()) {
            statement.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS expenses ("
                            + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                            + "description TEXT NOT NULL, "
                            + "category TEXT NOT NULL, "
                            + "type TEXT NOT NULL CHECK (type IN ('INCOME','EXPENSE')), "
                            + "amount REAL NOT NULL CHECK (amount > 0), "
                            + "date TEXT NOT NULL"
                            + ")"
            );
        }
        System.out.println("DB ready");
    }
}
