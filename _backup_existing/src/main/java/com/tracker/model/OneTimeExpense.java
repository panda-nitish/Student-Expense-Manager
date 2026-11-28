package com.tracker.model;

import java.time.LocalDate;

/**
 * Represents a single non-recurring expense transaction.
 */
public class OneTimeExpense extends Expense {
    private String note;

    public OneTimeExpense(int id, String title, double amount, Category category, LocalDate date, String note) {
        super(id, title, amount, category, date);
        this.note = (note == null || note.isBlank()) ? "Standard One-Time Expense" : note;
    }

    public OneTimeExpense(String title, double amount, Category category, LocalDate date, String note) {
        this(0, title, amount, category, date, note);
    }

    public OneTimeExpense(String title, double amount, Category category, LocalDate date) {
        this(0, title, amount, category, date, "Standard One-Time Expense");
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    @Override
    public String getExpenseType() {
        return "One-Time";
    }

    @Override
    public String getDetails() {
        return note;
    }
}
