package com.tracker.model;

import java.time.LocalDate;

/**
 * Represents a recurring expense (e.g. rent, subscription, utilities) with a billing cycle frequency.
 */
public class RecurringExpense extends Expense {
    private String frequency; // e.g. "Weekly", "Monthly", "Yearly"

    public RecurringExpense(int id, String title, double amount, Category category, LocalDate date, String frequency) {
        super(id, title, amount, category, date);
        this.frequency = (frequency == null || frequency.isBlank()) ? "Monthly" : frequency;
    }

    public RecurringExpense(String title, double amount, Category category, LocalDate date, String frequency) {
        this(0, title, amount, category, date, frequency);
    }

    public String getFrequency() {
        return frequency;
    }

    public void setFrequency(String frequency) {
        this.frequency = frequency;
    }

    @Override
    public String getExpenseType() {
        return "Recurring";
    }

    @Override
    public String getDetails() {
        return "Billed " + frequency;
    }
}
