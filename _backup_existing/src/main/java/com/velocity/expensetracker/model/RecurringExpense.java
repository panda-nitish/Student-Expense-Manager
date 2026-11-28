package com.velocity.expensetracker.model;

import java.time.LocalDate;

// SYLLABUS UNIT 1: Inheritance (extends abstract class Expense)
/**
 * Represents a repeating expense (e.g. monthly rent, subscriptions, weekly transit pass).
 */
public class RecurringExpense extends Expense {

    // SYLLABUS UNIT 1: Encapsulation - Additional specialized field
    private String frequency; // e.g., "Monthly", "Weekly", "Yearly"

    // Constructor with ID, date, and frequency
    public RecurringExpense(int id, double amount, Category category, LocalDate date, String description, String frequency) {
        // SYLLABUS UNIT 1: super keyword invoking parent constructor
        super(id, amount, category, date, description);
        this.frequency = (frequency != null && !frequency.isBlank()) ? frequency : "Monthly";
    }

    // Constructor without ID
    public RecurringExpense(double amount, Category category, LocalDate date, String description, String frequency) {
        super(amount, category, date, description);
        this.frequency = (frequency != null && !frequency.isBlank()) ? frequency : "Monthly";
    }

    // Constructor with default current date and default frequency "Monthly"
    public RecurringExpense(double amount, Category category, String description) {
        super(amount, category, description);
        this.frequency = "Monthly";
    }

    // Getter and Setter
    public String getFrequency() {
        return frequency;
    }

    public void setFrequency(String frequency) {
        this.frequency = frequency;
    }

    // SYLLABUS UNIT 1: Polymorphism & Method Overriding
    @Override
    public String getExpenseType() {
        return "Recurring (" + frequency + ")";
    }

    // SYLLABUS UNIT 1: Method Overriding
    @Override
    public String toString() {
        return super.toString() + " [Billed: " + frequency + "]";
    }
}
