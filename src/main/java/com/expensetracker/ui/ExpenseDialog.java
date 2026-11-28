package com.expensetracker.ui;

import com.expensetracker.model.Expense;
import com.expensetracker.model.TransactionType;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

/**
 * Shows a form for adding or editing a transaction.
 */
public class ExpenseDialog extends JDialog {

    private final JTextField descriptionField = new JTextField();
    private final JComboBox<String> categoryBox = new JComboBox<>(MainFrame.CATEGORIES);
    private final JComboBox<TransactionType> typeBox = new JComboBox<>(TransactionType.values());
    private final JTextField amountField = new JTextField();
    private final JTextField dateField = new JTextField();
    private Expense result;
    private final Integer editingId;

    /**
     * Creates the dialog for a new transaction or an existing one.
     */
    public ExpenseDialog(JFrame owner, Expense existing) {
        super(owner, true);
        this.editingId = existing == null ? null : existing.id();
        setTitle(existing == null ? "Add Transaction" : "Edit Transaction");
        setLayout(new BorderLayout(10, 10));
        add(buildForm(), BorderLayout.CENTER);
        add(buildButtons(), BorderLayout.SOUTH);
        fillFields(existing);
        pack();
        setLocationRelativeTo(owner);
    }

    /**
     * Builds the input form fields.
     */
    private JPanel buildForm() {
        JPanel panel = new JPanel(new GridLayout(0, 2, 8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        panel.add(new JLabel("Description:"));
        panel.add(descriptionField);
        panel.add(new JLabel("Category:"));
        panel.add(categoryBox);
        panel.add(new JLabel("Type:"));
        panel.add(typeBox);
        panel.add(new JLabel("Amount:"));
        panel.add(amountField);
        panel.add(new JLabel("Date (yyyy-MM-dd):"));
        panel.add(dateField);
        return panel;
    }

    /**
     * Builds the Save and Cancel buttons.
     */
    private JPanel buildButtons() {
        JPanel panel = new JPanel();
        JButton saveButton = new JButton("Save");
        JButton cancelButton = new JButton("Cancel");
        saveButton.addActionListener(e -> onSave());
        cancelButton.addActionListener(e -> dispose());
        panel.add(saveButton);
        panel.add(cancelButton);
        return panel;
    }

    /**
     * Fills fields when editing, or sets defaults for a new transaction.
     */
    private void fillFields(Expense existing) {
        if (existing == null) {
            dateField.setText(LocalDate.now().toString());
            typeBox.setSelectedItem(TransactionType.EXPENSE);
            return;
        }
        descriptionField.setText(existing.description());
        categoryBox.setSelectedItem(existing.category());
        typeBox.setSelectedItem(existing.type());
        amountField.setText(String.format(java.util.Locale.US, "%.2f", existing.amount()));
        dateField.setText(existing.date().toString());
    }

    /**
     * Validates input, creates the result, and closes the dialog on success.
     */
    private void onSave() {
        String description = descriptionField.getText().trim();
        if (description.isEmpty()) {
            showError("Please enter a description.");
            return;
        }
        double amount;
        try {
            amount = Double.parseDouble(amountField.getText().trim());
        } catch (NumberFormatException ex) {
            showError("Amount must be a number greater than 0.");
            return;
        }
        if (amount <= 0) {
            showError("Amount must be greater than 0.");
            return;
        }
        LocalDate date;
        try {
            date = LocalDate.parse(dateField.getText().trim());
        } catch (DateTimeParseException ex) {
            showError("Date must be in yyyy-MM-dd format.");
            return;
        }
        String category = (String) categoryBox.getSelectedItem();
        TransactionType type = (TransactionType) typeBox.getSelectedItem();
        int id = editingId == null ? 0 : editingId;
        result = new Expense(id, description, category, type, amount, date);
        dispose();
    }

    /**
     * Shows a friendly validation error message.
     */
    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Please check your input", JOptionPane.ERROR_MESSAGE);
    }

    /**
     * Returns the saved transaction, or null if the user cancelled.
     */
    public Expense getResult() {
        return result;
    }
}
