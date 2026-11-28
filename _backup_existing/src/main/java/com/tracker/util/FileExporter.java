package com.tracker.util;

import com.tracker.model.Budget;
import com.tracker.model.Expense;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Utility class utilizing low-level I/O streams (FileOutputStream) to export
 * financial records and budget status to a plain text (.txt) file.
 */
public class FileExporter {

    /**
     * Exports expenses and budget metrics to a specified text file using FileOutputStream.
     *
     * @param expenses the list of expenses to export
     * @param budget the current budget status
     * @param targetFile the destination .txt file
     * @throws IOException if writing to disk fails
     */
    public static void exportToTextFile(List<Expense> expenses, Budget budget, File targetFile) throws IOException {
        StringBuilder sb = new StringBuilder();
        DateTimeFormatter dtf = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

        sb.append("========================================================================\n");
        sb.append("                    EXPENSE & BUDGET SUMMARY REPORT                     \n");
        sb.append("                 Generated on: ").append(LocalDateTime.now().format(dtf)).append("\n");
        sb.append("========================================================================\n\n");

        sb.append(String.format("Total Budget Limit : $%.2f\n", budget.getTotalLimit()));
        sb.append(String.format("Total Amount Spent : $%.2f\n", budget.getCurrentSpent()));
        sb.append(String.format("Budget Used (%%)    : %.2f%%\n", budget.getPercentageUsed()));
        sb.append(String.format("Remaining Balance  : $%.2f\n\n", budget.getRemainingBudget()));

        sb.append("------------------------------------------------------------------------\n");
        sb.append(String.format("%-5s | %-20s | %-10s | %-15s | %-12s | %-12s\n",
                "ID", "Title", "Amount", "Category", "Type", "Details"));
        sb.append("------------------------------------------------------------------------\n");

        for (Expense exp : expenses) {
            sb.append(String.format("%-5d | %-20s | $%-9.2f | %-15s | %-12s | %-12s\n",
                    exp.getId(),
                    truncate(exp.getTitle(), 20),
                    exp.getAmount(),
                    truncate(exp.getCategory().getDisplayName(), 15),
                    truncate(exp.getExpenseType(), 12),
                    truncate(exp.getDetails(), 12)
            ));
        }

        sb.append("------------------------------------------------------------------------\n");
        sb.append("End of Report\n");

        byte[] reportBytes = sb.toString().getBytes(StandardCharsets.UTF_8);

        // Uses FileOutputStream as specified in the architecture
        try (FileOutputStream fos = new FileOutputStream(targetFile)) {
            fos.write(reportBytes);
            fos.flush();
        }
    }

    private static String truncate(String text, int maxLength) {
        if (text == null) return "";
        return text.length() > maxLength ? text.substring(0, maxLength - 3) + "..." : text;
    }
}
