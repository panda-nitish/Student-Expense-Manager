package com.velocity.expensetracker.model;

// SYLLABUS UNIT 1: Enumerations (Type-Safe Constants)
/**
 * Represents predefined expense categories.
 * Using an Enum prevents invalid category strings and ensures type safety.
 */
public enum Category {
    FOOD("Food & Dining"),
    TRANSPORT("Transport"),
    BOOKS("Books & Supplies"),
    RENT("Rent & Housing"),
    ENTERTAINMENT("Entertainment"),
    OTHER("Other");

    private final String displayName;

    // Enum Constructor
    Category(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
