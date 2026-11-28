package com.tracker.dao;

import com.tracker.exception.DatabaseException;
import com.tracker.model.Expense;

import java.util.List;

/**
 * Data Access Object (DAO) Interface defining contracts for expense persistence operations.
 */
public interface ExpenseDAO {
    void addExpense(Expense expense) throws DatabaseException;
    List<Expense> getAllExpenses() throws DatabaseException;
    void deleteExpense(int id) throws DatabaseException;
    double getTotalAmount() throws DatabaseException;
}
