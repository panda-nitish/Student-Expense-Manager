package com.tracker.model;

/**
 * Enumeration representing predefined spending categories.
 */
public enum Category {
    FOOD("Food & Dining"),
    TRANSPORTATION("Transportation"),
    HOUSING("Housing & Rent"),
    UTILITIES("Utilities & Bills"),
    ENTERTAINMENT("Entertainment"),
    HEALTHCARE("Healthcare"),
    SHOPPING("Shopping"),
    OTHER("Other");

    private final String displayName;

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
