package com.tracker.model;

/**
 * Model representing a user's spending budget and limit.
 */
public class Budget {
    private double totalLimit;
    private double currentSpent;

    public Budget(double totalLimit) {
        this.totalLimit = totalLimit;
        this.currentSpent = 0.0;
    }

    public Budget(double totalLimit, double currentSpent) {
        this.totalLimit = totalLimit;
        this.currentSpent = currentSpent;
    }

    public double getTotalLimit() {
        return totalLimit;
    }

    public void setTotalLimit(double totalLimit) {
        this.totalLimit = totalLimit;
    }

    public double getCurrentSpent() {
        return currentSpent;
    }

    public void setCurrentSpent(double currentSpent) {
        this.currentSpent = currentSpent;
    }

    /**
     * Calculates the percentage of the budget used.
     * @return percentage as a double (e.g. 75.5 for 75.5%)
     */
    public double getPercentageUsed() {
        if (totalLimit <= 0) {
            return 0.0;
        }
        return (currentSpent / totalLimit) * 100.0;
    }

    public double getRemainingBudget() {
        return Math.max(0, totalLimit - currentSpent);
    }

    public boolean isExceeded() {
        return currentSpent > totalLimit;
    }
}
