package com.velocity.expensetracker.exception;

// SYLLABUS UNIT 2: Custom Exception Handling (Checked Exception)
/**
 * Custom checked exception thrown when an expense amount is invalid
 * (e.g., negative value, zero, or non-numeric input).
 * Extends java.lang.Exception to enforce explicit compile-time handling.
 */
public class InvalidAmountException extends Exception {

    // Overloaded Constructor 1: Default message
    public InvalidAmountException() {
        super("Invalid amount entered. Expense amount must be strictly greater than $0.00.");
    }

    // Overloaded Constructor 2: Custom message
    public InvalidAmountException(String message) {
        super(message);
    }

    // Overloaded Constructor 3: Message with root cause
    public InvalidAmountException(String message, Throwable cause) {
        super(message, cause);
    }
}
