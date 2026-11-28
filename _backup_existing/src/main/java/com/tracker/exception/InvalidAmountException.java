package com.tracker.exception;

/**
 * Custom exception thrown when an entered financial amount is invalid (e.g. non-positive or malformed).
 */
public class InvalidAmountException extends Exception {
    public InvalidAmountException(String message) {
        super(message);
    }

    public InvalidAmountException(String message, Throwable cause) {
        super(message, cause);
    }
}
