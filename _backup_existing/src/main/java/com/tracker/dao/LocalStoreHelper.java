package com.tracker.dao;

import com.tracker.exception.DatabaseException;
import com.tracker.model.Category;
import com.tracker.model.Expense;
import com.tracker.model.OneTimeExpense;
import com.tracker.model.RecurringExpense;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Portable file-backed implementation of ExpenseDAO.
 * Implements the Factory Pattern to instantiate OneTimeExpense vs RecurringExpense.
 * Operates with pure Java standard library without requiring external JDBC drivers.
 */
public class LocalStoreHelper implements ExpenseDAO {
    private final File dataFile;
    private int nextId = 1;

    public LocalStoreHelper(String filePath) {
        this.dataFile = new File(filePath);
        initializeStorage();
    }

    public LocalStoreHelper() {
        this("expenses_store.txt");
    }

    private void initializeStorage() {
        if (!dataFile.exists()) {
            try {
                dataFile.createNewFile();
            } catch (IOException e) {
                System.err.println("Failed to create storage file: " + e.getMessage());
            }
        }
    }

    @Override
    public synchronized void addExpense(Expense expense) throws DatabaseException {
        List<Expense> all = getAllExpenses();
        int maxId = 0;
        for (Expense e : all) {
            if (e.getId() > maxId) maxId = e.getId();
        }
        expense.setId(maxId + 1);
        all.add(0, expense);
        saveAll(all);
    }

    @Override
    public synchronized List<Expense> getAllExpenses() throws DatabaseException {
        List<Expense> list = new ArrayList<>();
        if (!dataFile.exists() || dataFile.length() == 0) {
            return list;
        }

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(new FileInputStream(dataFile), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) continue;

                // Format: ID|TITLE|AMOUNT|CATEGORY|DATE|EXPENSE_TYPE|DETAIL
                String[] parts = line.split("\\|", -1);
                if (parts.length >= 7) {
                    int id = Integer.parseInt(parts[0]);
                    String title = parts[1];
                    double amount = Double.parseDouble(parts[2]);
                    Category category = Category.valueOf(parts[3]);
                    LocalDate date = LocalDate.parse(parts[4]);
                    String expenseType = parts[5];
                    String detail = parts[6];

                    // Factory Method Call
                    Expense exp = createExpense(id, title, amount, category, date, expenseType, detail);
                    list.add(exp);
                }
            }
        } catch (Exception e) {
            throw new DatabaseException("Failed to read expenses from storage.", e);
        }

        return list;
    }

    @Override
    public synchronized void deleteExpense(int id) throws DatabaseException {
        List<Expense> all = getAllExpenses();
        boolean removed = all.removeIf(e -> e.getId() == id);
        if (removed) {
            saveAll(all);
        }
    }

    @Override
    public synchronized double getTotalAmount() throws DatabaseException {
        List<Expense> all = getAllExpenses();
        double total = 0.0;
        for (Expense e : all) {
            total += e.getAmount();
        }
        return total;
    }

    private void saveAll(List<Expense> expenses) throws DatabaseException {
        try (BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(dataFile), StandardCharsets.UTF_8))) {
            for (Expense e : expenses) {
                String typeStr = e.getExpenseType().startsWith("Recurring") ? "RECURRING" : "ONE_TIME";
                String line = String.format("%d|%s|%.2f|%s|%s|%s|%s\n",
                        e.getId(),
                        e.getTitle().replace("|", " "),
                        e.getAmount(),
                        e.getCategory().name(),
                        e.getDate().toString(),
                        typeStr,
                        e.getDetails().replace("|", " "));
                writer.write(line);
            }
        } catch (IOException e) {
            throw new DatabaseException("Failed to save expenses to storage.", e);
        }
    }

    /**
     * Factory Method: Instantiates polymorphic Expense (OneTimeExpense or RecurringExpense).
     */
    public Expense createExpense(int id, String title, double amount, Category category,
                                 LocalDate date, String expenseType, String detail) {
        if ("RECURRING".equalsIgnoreCase(expenseType)) {
            String frequency = (detail != null && detail.startsWith("Billed "))
                    ? detail.replace("Billed ", "")
                    : (detail != null && !detail.isBlank() ? detail : "Monthly");
            return new RecurringExpense(id, title, amount, category, date, frequency);
        } else {
            return new OneTimeExpense(id, title, amount, category, date, detail);
        }
    }
}
