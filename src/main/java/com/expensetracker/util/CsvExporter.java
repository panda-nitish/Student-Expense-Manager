package com.expensetracker.util;

import com.expensetracker.model.Expense;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Saves a list of transactions to a CSV file.
 */
public class CsvExporter {

    /**
     * Writes the given transactions to the selected file in CSV format.
     */
    public void export(List<Expense> expenses, Path file) throws IOException {
        try (BufferedWriter writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            writer.write("Date,Description,Category,Type,Amount");
            writer.newLine();
            for (Expense expense : expenses) {
                writer.write(toCsvLine(expense));
                writer.newLine();
            }
        }
    }

    /**
     * Converts one transaction into a safe CSV row.
     */
    private String toCsvLine(Expense expense) {
        return String.join(",",
                escape(expense.date().toString()),
                escape(expense.description()),
                escape(expense.category()),
                escape(expense.type().name()),
                escape(String.format(java.util.Locale.US, "%.2f", expense.amount()))
        );
    }

    /**
     * Escapes quotes and wraps a value so commas are handled safely.
     */
    private String escape(String value) {
        String safe = value == null ? "" : value;
        String escaped = safe.replace("\"", "\"\"");
        return "\"" + escaped + "\"";
    }
}
