package com.tracker.dao;

import com.tracker.exception.DatabaseException;
import com.tracker.model.Category;
import com.tracker.model.Expense;
import com.tracker.model.OneTimeExpense;
import com.tracker.model.RecurringExpense;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Concrete implementation of ExpenseDAO using JDBC.
 * Acts as a Factory for creating polymorphic Expense objects (OneTimeExpense / RecurringExpense).
 */
public class DatabaseHelper implements ExpenseDAO {

    @Override
    public void addExpense(Expense expense) throws DatabaseException {
        String insertSQL = "INSERT INTO expenses (title, amount, category, date, expense_type, detail) VALUES (?, ?, ?, ?, ?, ?)";
        Connection conn = DBConnection.getInstance().getConnection();

        try (PreparedStatement pstmt = conn.prepareStatement(insertSQL, Statement.RETURN_GENERATED_KEYS)) {
            pstmt.setString(1, expense.getTitle());
            pstmt.setDouble(2, expense.getAmount());
            pstmt.setString(3, expense.getCategory().name());
            pstmt.setString(4, expense.getDate().toString());
            pstmt.setString(5, expense.getExpenseType().startsWith("Recurring") ? "RECURRING" : "ONE_TIME");
            pstmt.setString(6, expense.getDetails());

            pstmt.executeUpdate();

            try (ResultSet generatedKeys = pstmt.getGeneratedKeys()) {
                if (generatedKeys.next()) {
                    expense.setId(generatedKeys.getInt(1));
                }
            }
        } catch (SQLException e) {
            throw new DatabaseException("Error inserting expense into database.", e);
        }
    }

    @Override
    public List<Expense> getAllExpenses() throws DatabaseException {
        List<Expense> expenses = new ArrayList<>();
        String selectSQL = "SELECT id, title, amount, category, date, expense_type, detail FROM expenses ORDER BY id DESC";
        Connection conn = DBConnection.getInstance().getConnection();

        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(selectSQL)) {

            while (rs.next()) {
                int id = rs.getInt("id");
                String title = rs.getString("title");
                double amount = rs.getDouble("amount");
                Category category = Category.valueOf(rs.getString("category"));
                LocalDate date = LocalDate.parse(rs.getString("date"));
                String expenseType = rs.getString("expense_type");
                String detail = rs.getString("detail");

                // Factory Method Call
                Expense expense = createExpense(id, title, amount, category, date, expenseType, detail);
                expenses.add(expense);
            }
        } catch (SQLException | IllegalArgumentException e) {
            throw new DatabaseException("Error retrieving expenses from database.", e);
        }

        return expenses;
    }

    @Override
    public void deleteExpense(int id) throws DatabaseException {
        String deleteSQL = "DELETE FROM expenses WHERE id = ?";
        Connection conn = DBConnection.getInstance().getConnection();

        try (PreparedStatement pstmt = conn.prepareStatement(deleteSQL)) {
            pstmt.setInt(1, id);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Error deleting expense with ID: " + id, e);
        }
    }

    @Override
    public double getTotalAmount() throws DatabaseException {
        String sumSQL = "SELECT SUM(amount) AS total FROM expenses";
        Connection conn = DBConnection.getInstance().getConnection();

        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sumSQL)) {
            if (rs.next()) {
                return rs.getDouble("total");
            }
            return 0.0;
        } catch (SQLException e) {
            throw new DatabaseException("Error calculating total spent.", e);
        }
    }

    /**
     * Factory Method: Instantiates appropriate Expense subclass based on the expense_type discriminator.
     */
    public Expense createExpense(int id, String title, double amount, Category category,
                                 LocalDate date, String expenseType, String detail) {
        if ("RECURRING".equalsIgnoreCase(expenseType)) {
            String frequency = (detail != null && detail.startsWith("Billed "))
                    ? detail.replace("Billed ", "")
                    : (detail != null ? detail : "Monthly");
            return new RecurringExpense(id, title, amount, category, date, frequency);
        } else {
            return new OneTimeExpense(id, title, amount, category, date, detail);
        }
    }
}
