package com.velocity.expensetracker.model;

import java.time.LocalDate;

// SYLLABUS UNIT 1: Abstraction (Abstract Class)
/**
 * Abstract base class representing a general expense.
 * Cannot be directly instantiated; must be extended by concrete subclasses.
 */
public abstract class Expense {

    // SYLLABUS UNIT 1: Encapsulation (Private instance variables)
    private int id;
    private double amount;
    private Category category;
    private LocalDate date;
    private String description;

    // SYLLABUS UNIT 1: Constructor Overloading - Constructor 1 (Full parameters including ID from database)
    public Expense(int id, double amount, Category category, LocalDate date, String description) {
        this.id = id;
        this.amount = amount;
        this.category = category;
        this.date = date;
        this.description = description;
    }

    // SYLLABUS UNIT 1: Constructor Overloading - Constructor 2 (Without ID, used before DB insert)
    public Expense(double amount, Category category, LocalDate date, String description) {
        this(0, amount, category, date, description);
    }

    // SYLLABUS UNIT 1: Constructor Overloading - Constructor 3 (Defaults to today's date)
    public Expense(double amount, Category category, String description) {
        this(0, amount, category, LocalDate.now(), description);
    }

    // SYLLABUS UNIT 1: Abstract Method (Must be implemented by subclasses)
    public abstract String getExpenseType();

    // --- SYLLABUS UNIT 1: Encapsulation (Getters & Setters) ---

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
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

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    // SYLLABUS UNIT 1: Method Overriding (Overriding Object.toString())
    @Override
    public String toString() {
        return String.format("[%s] #%d: %s - $%.2f (%s on %s)",
                getExpenseType(), id, description, amount, category.getDisplayName(), date);
    }
}
