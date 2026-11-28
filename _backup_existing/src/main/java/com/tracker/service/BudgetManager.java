package com.tracker.service;

import com.tracker.exception.InvalidAmountException;
import com.tracker.model.Budget;

/**
 * Business service responsible for budget tracking and percentage calculations.
 */
public class BudgetManager {
    private final Budget budget;

    public BudgetManager(double initialLimit) {
        this.budget = new Budget(initialLimit);
    }

    public Budget getBudget() {
        return budget;
    }

    public void updateLimit(double newLimit) throws InvalidAmountException {
        if (newLimit <= 0) {
            throw new InvalidAmountException("Budget limit must be positive.");
        }
        budget.setTotalLimit(newLimit);
    }

    public void updateSpent(double totalSpent) {
        budget.setCurrentSpent(totalSpent);
    }

    /**
     * Calculates the percentage of the budget used.
     * @return percentage (0.0 to 100.0+)
     */
    public double calculatePercentageUsed() {
        return budget.getPercentageUsed();
    }

    /**
     * Checks if current spending exceeds a specific percentage threshold (e.g., 80% or 100%).
     */
    public boolean isThresholdExceeded(double thresholdPercent) {
        return calculatePercentageUsed() >= thresholdPercent;
    }

    public double getRemainingBudget() {
        return budget.getRemainingBudget();
    }
}
