package com.expensetracker.dao;

import com.expensetracker.db.Database;
import com.expensetracker.model.Expense;
import com.expensetracker.model.TransactionType;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

/**
 * Handles all database reads and writes for expense transactions.
 */
public class ExpenseDao {

    /**
     * Inserts a new transaction and returns the saved record with its generated id.
     */
    public Expense insert(Expense expense) throws SQLException {
        String sql = "INSERT INTO expenses (description, category, type, amount, date) VALUES (?, ?, ?, ?, ?)";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, expense.description());
            statement.setString(2, expense.category());
            statement.setString(3, expense.type().name());
            statement.setDouble(4, expense.amount());
            statement.setString(5, expense.date().toString());
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    return new Expense(keys.getInt(1), expense.description(), expense.category(),
                            expense.type(), expense.amount(), expense.date());
                }
            }
        }
        throw new SQLException("Could not save the transaction.");
    }

    /**
     * Updates an existing transaction by id.
     */
    public void update(Expense expense) throws SQLException {
        String sql = "UPDATE expenses SET description = ?, category = ?, type = ?, amount = ?, date = ? WHERE id = ?";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, expense.description());
            statement.setString(2, expense.category());
            statement.setString(3, expense.type().name());
            statement.setDouble(4, expense.amount());
            statement.setString(5, expense.date().toString());
            statement.setInt(6, expense.id());
            statement.executeUpdate();
        }
    }

    /**
     * Deletes a transaction by id.
     */
    public void delete(int id) throws SQLException {
        String sql = "DELETE FROM expenses WHERE id = ?";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            statement.executeUpdate();
        }
    }

    /**
     * Returns all transactions, newest date first.
     */
    public List<Expense> findAll() throws SQLException {
        String sql = "SELECT id, description, category, type, amount, date FROM expenses ORDER BY date DESC, id DESC";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            return readExpenses(resultSet);
        }
    }

    /**
     * Returns transactions for the given month, newest date first. If month is null, returns all transactions.
     */
    public List<Expense> findByMonth(YearMonth month) throws SQLException {
        if (month == null) {
            return findAll();
        }
        String sql = "SELECT id, description, category, type, amount, date FROM expenses "
                + "WHERE strftime('%Y-%m', date) = ? ORDER BY date DESC, id DESC";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, month.toString());
            try (ResultSet resultSet = statement.executeQuery()) {
                return readExpenses(resultSet);
            }
        }
    }

    /**
     * Returns all months that have data, newest first.
     */
    public List<YearMonth> findAvailableMonths() throws SQLException {
        String sql = "SELECT DISTINCT strftime('%Y-%m', date) AS month FROM expenses ORDER BY month DESC";
        List<YearMonth> months = new ArrayList<>();
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                String value = resultSet.getString("month");
                if (value != null && !value.isBlank()) {
                    months.add(YearMonth.parse(value));
                }
            }
        }
        return months;
    }

    /**
     * Returns the total amount for a transaction type in a month. If month is null, sums all time.
     */
    public double sumByType(YearMonth month, TransactionType type) throws SQLException {
        String sql;
        if (month == null) {
            sql = "SELECT COALESCE(SUM(amount), 0) AS total FROM expenses WHERE type = ?";
        } else {
            sql = "SELECT COALESCE(SUM(amount), 0) AS total FROM expenses WHERE type = ? AND strftime('%Y-%m', date) = ?";
        }
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, type.name());
            if (month != null) {
                statement.setString(2, month.toString());
            }
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return resultSet.getDouble("total");
                }
            }
        }
        return 0.0;
    }

    /**
     * Converts result rows into Expense records.
     */
    private List<Expense> readExpenses(ResultSet resultSet) throws SQLException {
        List<Expense> expenses = new ArrayList<>();
        while (resultSet.next()) {
            expenses.add(new Expense(
                    resultSet.getInt("id"),
                    resultSet.getString("description"),
                    resultSet.getString("category"),
                    TransactionType.valueOf(resultSet.getString("type")),
                    resultSet.getDouble("amount"),
                    LocalDate.parse(resultSet.getString("date"))
            ));
        }
        return expenses;
    }
}
