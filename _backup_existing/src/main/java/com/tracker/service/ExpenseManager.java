package com.tracker.service;

import com.tracker.dao.ExpenseDAO;
import com.tracker.exception.DatabaseException;
import com.tracker.exception.InvalidAmountException;
import com.tracker.model.Category;
import com.tracker.model.Expense;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Business service managing expense data.
 * Internally maintains an ArrayList of expenses for sequential access
 * and a HashMap for fast aggregated category-wise totals.
 */
public class ExpenseManager {
    private final ExpenseDAO expenseDAO;
    private final List<Expense> expenseList;
    private final Map<Category, Double> categoryTotalsMap;

    public ExpenseManager(ExpenseDAO expenseDAO) {
        this.expenseDAO = expenseDAO;
        this.expenseList = new ArrayList<>();
        this.categoryTotalsMap = new HashMap<>();
    }

    /**
     * Loads existing expenses from database into in-memory collections.
     */
    public void loadExpenses() throws DatabaseException {
        expenseList.clear();
        categoryTotalsMap.clear();

        List<Expense> fromDb = expenseDAO.getAllExpenses();
        expenseList.addAll(fromDb);

        // Populate HashMap by Category
        for (Expense exp : expenseList) {
            categoryTotalsMap.put(
                    exp.getCategory(),
                    categoryTotalsMap.getOrDefault(exp.getCategory(), 0.0) + exp.getAmount()
            );
        }
    }

    /**
     * Adds an expense after validating business rules.
     * Throws InvalidAmountException if amount <= 0.
     */
    public void addExpense(Expense expense) throws InvalidAmountException, DatabaseException {
        if (expense.getAmount() <= 0 || Double.isNaN(expense.getAmount()) || Double.isInfinite(expense.getAmount())) {
            throw new InvalidAmountException("Expense amount must be strictly greater than $0.00.");
        }

        // Persist via DAO
        expenseDAO.addExpense(expense);

        // Update in-memory collections (ArrayList + HashMap)
        expenseList.add(0, expense);
        categoryTotalsMap.put(
                expense.getCategory(),
                categoryTotalsMap.getOrDefault(expense.getCategory(), 0.0) + expense.getAmount()
        );
    }

    /**
     * Deletes an expense by ID.
     */
    public void deleteExpense(Expense expense) throws DatabaseException {
        expenseDAO.deleteExpense(expense.getId());
        expenseList.remove(expense);

        // Recalculate HashMap totals
        categoryTotalsMap.clear();
        for (Expense exp : expenseList) {
            categoryTotalsMap.put(
                    exp.getCategory(),
                    categoryTotalsMap.getOrDefault(exp.getCategory(), 0.0) + exp.getAmount()
            );
        }
    }

    public List<Expense> getExpenseList() {
        return new ArrayList<>(expenseList);
    }

    public Map<Category, Double> getCategoryTotalsMap() {
        return new HashMap<>(categoryTotalsMap);
    }

    public double getTotalSpent() {
        double total = 0.0;
        for (double val : categoryTotalsMap.values()) {
            total += val;
        }
        return total;
    }
}
