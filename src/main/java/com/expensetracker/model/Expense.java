package com.expensetracker.model;

import java.time.LocalDate;

/**
 * Stores one income or expense transaction.
 */
public record Expense(
        int id,
        String description,
        String category,
        TransactionType type,
        double amount,
        LocalDate date
) {
}
