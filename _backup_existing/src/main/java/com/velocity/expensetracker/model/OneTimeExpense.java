package com.velocity.expensetracker.model;

import java.time.LocalDate;

// SYLLABUS UNIT 1: Inheritance (extends abstract class Expense)
/**
 * Represents a one-off, non-recurring expense (e.g. buying books, dining out).
 */
public class OneTimeExpense extends Expense {

    // Constructor with ID (from database)
    public OneTimeExpense(int id, double amount, Category category, LocalDate date, String description) {
        // SYLLABUS UNIT 1: super keyword calling parent class constructor
        super(id, amount, category, date, description);
    }

    // Constructor without ID (for newly created expense)
    public OneTimeExpense(double amount, Category category, LocalDate date, String description) {
        super(amount, category, date, description);
    }

    // Constructor with default current date
    public OneTimeExpense(double amount, Category category, String description) {
        super(amount, category, description);
    }

    // SYLLABUS UNIT 1: Polymorphism & Method Overriding
    @Override
    public String getExpenseType() {
        return "One-Time";
    }

    // SYLLABUS UNIT 1: Method Overriding
    @Override
    public String toString() {
        return super.toString() + " [Single Occurrence]";
    }
}
