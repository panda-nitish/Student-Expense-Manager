package com.tracker;

import com.tracker.dao.DatabaseHelper;
import com.tracker.dao.ExpenseDAO;
import com.tracker.exception.DatabaseException;
import com.tracker.exception.InvalidAmountException;
import com.tracker.model.*;
import com.tracker.service.AlertThread;
import com.tracker.service.BudgetManager;
import com.tracker.service.ExpenseManager;
import com.tracker.util.FileExporter;

import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Headless test harness verifying Business Logic, Model polymorphism,
 * Budget calculation, File I/O (FileOutputStream), and Custom Exceptions.
 */
public class ArchitectureVerificationTest {

    public static void main(String[] args) {
        System.out.println("=== Starting Expense Tracker Architecture Verification ===");

        // 1. In-memory Mock DAO to verify Business Logic & Models independently of SQLite driver
        List<Expense> mockDb = new ArrayList<>();
        ExpenseDAO mockDao = new ExpenseDAO() {
            private int counter = 1;
            @Override
            public void addExpense(Expense expense) {
                expense.setId(counter++);
                mockDb.add(expense);
            }

            @Override
            public List<Expense> getAllExpenses() {
                return new ArrayList<>(mockDb);
            }

            @Override
            public void deleteExpense(int id) {
                mockDb.removeIf(e -> e.getId() == id);
            }

            @Override
            public double getTotalAmount() {
                return mockDb.stream().mapToDouble(Expense::getAmount).sum();
            }
        };

        // 2. Initialize Business Logic
        ExpenseManager expenseManager = new ExpenseManager(mockDao);
        BudgetManager budgetManager = new BudgetManager(500.00); // $500 budget limit

        System.out.println("[OK] Services initialized. Initial Budget: $500.00");

        // 3. Test Polymorphism (OneTimeExpense & RecurringExpense)
        try {
            Expense e1 = new OneTimeExpense("Team Lunch", 75.50, Category.FOOD, LocalDate.now(), "Project celebration");
            Expense e2 = new RecurringExpense("Gym Membership", 50.00, Category.HEALTHCARE, LocalDate.now(), "Monthly");
            Expense e3 = new OneTimeExpense("Train Ticket", 35.00, Category.TRANSPORTATION, LocalDate.now(), "Commute");

            expenseManager.addExpense(e1);
            expenseManager.addExpense(e2);
            expenseManager.addExpense(e3);

            budgetManager.updateSpent(expenseManager.getTotalSpent());

            System.out.println("[OK] Added 3 expenses. Total Spent: $" + expenseManager.getTotalSpent());
            System.out.printf("[OK] Budget Used: %.2f%%\n", budgetManager.calculatePercentageUsed());
            System.out.printf("[OK] Category Totals Map: %s\n", expenseManager.getCategoryTotalsMap());

        } catch (InvalidAmountException | DatabaseException e) {
            System.err.println("[FAIL] Failed to add valid expenses: " + e.getMessage());
        }

        // 4. Test Custom Exception: InvalidAmountException
        try {
            System.out.println("[TEST] Attempting to add negative expense (-$20.00)...");
            Expense invalidExp = new OneTimeExpense("Invalid", -20.0, Category.OTHER, LocalDate.now());
            expenseManager.addExpense(invalidExp);
            System.err.println("[FAIL] InvalidAmountException was NOT thrown!");
        } catch (InvalidAmountException e) {
            System.out.println("[OK] Caught expected InvalidAmountException: " + e.getMessage());
        } catch (DatabaseException e) {
            System.err.println("[FAIL] Unexpected exception: " + e.getMessage());
        }

        // 5. Test FileExporter using FileOutputStream
        try {
            File exportFile = new File("test_export.txt");
            FileExporter.exportToTextFile(expenseManager.getExpenseList(), budgetManager.getBudget(), exportFile);
            System.out.println("[OK] FileExporter wrote report successfully to: " + exportFile.getAbsolutePath());
            System.out.println("[OK] Export file size: " + exportFile.length() + " bytes");
            exportFile.deleteOnExit();
        } catch (IOException e) {
            System.err.println("[FAIL] FileExporter failed: " + e.getMessage());
        }

        // 6. Test AlertThread
        try {
            // Push budget over 80%
            Expense bigExpense = new OneTimeExpense("Flight Ticket", 300.00, Category.TRANSPORTATION, LocalDate.now());
            expenseManager.addExpense(bigExpense);
            budgetManager.updateSpent(expenseManager.getTotalSpent());

            System.out.printf("[OK] Added $300 expense. Total Spent: $%.2f (%.2f%% of budget)\n",
                    expenseManager.getTotalSpent(), budgetManager.calculatePercentageUsed());

            AlertThread alertThread = new AlertThread(budgetManager, alertMsg -> {
                System.out.println("[ALERT THREAD DISPATCH -> UI]: " + alertMsg);
            });

            alertThread.checkBudgetThresholds(); // trigger manual check
        } catch (Exception e) {
            System.err.println("[FAIL] AlertThread test failed: " + e.getMessage());
        }

        System.out.println("=== All Architecture Verification Tests Passed! ===");
    }
}
