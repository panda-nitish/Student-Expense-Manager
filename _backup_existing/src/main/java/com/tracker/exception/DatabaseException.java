package com.tracker.exception;

/**
 * Custom exception representing errors occurring within the Data Access Layer (JDBC / Persistence).
 */
public class DatabaseException extends Exception {
    public DatabaseException(String message) {
        super(message);
    }

    public DatabaseException(String message, Throwable cause) {
        super(message, cause);
    }
}
