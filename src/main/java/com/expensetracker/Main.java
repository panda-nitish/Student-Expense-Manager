package com.expensetracker;

import com.expensetracker.db.Database;
import com.expensetracker.ui.MainFrame;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

/**
 * Starts the Student Expense Tracker desktop app.
 */
public class Main {

    /**
     * Creates the database/table and opens the main window on the Swing thread.
     */
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                Database.initialize();
                MainFrame frame = new MainFrame();
                frame.setVisible(true);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(
                        null,
                        "The app could not start.\n" + ex.getMessage(),
                        "Startup error",
                        JOptionPane.ERROR_MESSAGE
                );
            } finally{
                JOptionPane.showMessageDialog(
                        null,
                        "The app started.\n"
                                + "You can now add, edit, delete, and export transactions.",
                        "Startup success",
                        JOptionPane.INFORMATION_MESSAGE
                );
                        
            }
        });
    }
}
