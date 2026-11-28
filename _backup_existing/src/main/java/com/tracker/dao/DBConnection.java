package com.tracker.dao;

import com.tracker.exception.DatabaseException;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Singleton class managing database connectivity.
 * Implements the Singleton Pattern to ensure a single, globally accessible connection.
 */
public class DBConnection {
    private static DBConnection instance;
    private Connection connection;
    private static final String DB_URL = "jdbc:sqlite:expenses.db";

    // Private constructor prevents direct instantiation
    private DBConnection() throws DatabaseException {
        try {
            this.connection = DriverManager.getConnection(DB_URL);
            initializeSchema();
        } catch (SQLException e) {
            throw new DatabaseException("Failed to establish database connection.", e);
        }
    }

    /**
     * Thread-safe Singleton access method.
     */
    public static synchronized DBConnection getInstance() throws DatabaseException {
        if (instance == null || isClosed(instance.connection)) {
            instance = new DBConnection();
        }
        return instance;
    }

    private static boolean isClosed(Connection conn) {
        try {
            return conn == null || conn.isClosed();
        } catch (SQLException e) {
            return true;
        }
    }

    /**
     * Returns the active database connection.
     */
    public Connection getConnection() {
        return connection;
    }

    /**
     * Initializes the SQLite database schema if the table does not exist.
     */
    private void initializeSchema() throws SQLException {
        String createTableSQL = """
            CREATE TABLE IF NOT EXISTS expenses (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                title TEXT NOT NULL,
                amount REAL NOT NULL,
                category TEXT NOT NULL,
                date TEXT NOT NULL,
                expense_type TEXT NOT NULL,
                detail TEXT
            );
        """;

        try (Statement stmt = connection.createStatement()) {
            stmt.execute(createTableSQL);
        }
    }
}
