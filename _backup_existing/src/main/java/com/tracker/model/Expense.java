package com.tracker.model;

import java.time.LocalDate;

/**
 * Abstract base class for all expense entries.
 * Demonstrates abstraction and polymorphism across different expense types.
 */
public abstract class Expense {
    protected int id;
    protected String title;
    protected double amount;
    protected Category category;
    protected LocalDate date;

    public Expense(int id, String title, double amount, Category category, LocalDate date) {
        this.id = id;
        this.title = title;
        this.amount = amount;
        this.category = category;
        this.date = date;
    }

    public Expense(String title, double amount, Category category, LocalDate date) {
        this(0, title, amount, category, date);
    }

    // Abstract methods to be implemented by subclasses
    public abstract String getExpenseType();
    public abstract String getDetails();

    // Getters and Setters
    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public double getAmount() {
        return amount;
    }

    public void setAmount(double amount) {
        this.amount = amount;
    }

    public Category getCategory() {
        return category;
    }

    public void setCategory(Category category) {
        this.category = category;
    }

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }

    @Override
    public String toString() {
        return String.format("[%s] %s: $%.2f (%s on %s)",
                getExpenseType(), title, amount, category.getDisplayName(), date);
    }
}
