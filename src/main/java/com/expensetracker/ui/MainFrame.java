package com.expensetracker.ui;

import com.expensetracker.dao.ExpenseDao;
import com.expensetracker.model.Expense;
import com.expensetracker.model.TransactionType;
import com.expensetracker.util.CsvExporter;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JToggleButton;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.prefs.Preferences;

/**
 * Shows the main window with the table, filters, summary cards, and actions.
 */
public class MainFrame extends JFrame {

    public static final String[] CATEGORIES = {
            "Food", "Rent", "Transport", "Books", "Tuition/Fees",
            "Entertainment", "Health", "Pocket Money", "Other"
    }; 

    private static final String ALL_TIME = "All Time";
    private static final String PREF_DARK = "darkMode";

    private final ExpenseDao expenseDao = new ExpenseDao();
    private final CsvExporter csvExporter = new CsvExporter();
    private final Preferences prefs = Preferences.userNodeForPackage(MainFrame.class);

    private final JComboBox<Object> monthFilter = new JComboBox<>();
    private final JLabel balanceLabel = createCardLabel();
    private final JLabel incomeLabel = createCardLabel();
    private final JLabel expenseLabel = createCardLabel();
    private final DefaultTableModel tableModel = createTableModel();
    private final JTable table = new JTable(tableModel);
    private final JToggleButton themeToggle = new JToggleButton("Dark mode");
    private final List<Expense> currentExpenses = new ArrayList<>();
    private boolean loadingFilter;

    /**
     * Creates the main window and loads the first view of data.
     */
    public MainFrame() {
        super("Student Expense Tracker");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(950, 600);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(10, 10));
        add(buildTopPanel(), BorderLayout.NORTH);
        add(buildTablePanel(), BorderLayout.CENTER);
        add(buildBottomPanel(), BorderLayout.SOUTH);
        setupTable();
        setupActions();
        applySavedTheme();
        reloadMonthsAndSelect(YearMonth.now());
        refreshData();
    }

    /**
     * Builds the month filter and summary cards at the top.
     */
    private JPanel buildTopPanel() {
        JPanel top = new JPanel(new BorderLayout(10, 10));
        top.setBorder(BorderFactory.createEmptyBorder(10, 10, 0, 10));
        JPanel filterPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        filterPanel.add(new JLabel("Month:"));
        filterPanel.add(monthFilter);
        filterPanel.add(themeToggle);
        top.add(filterPanel, BorderLayout.NORTH);
        top.add(buildSummaryPanel(), BorderLayout.CENTER);
        return top;
    }

    /**
     * Builds the summary cards for balance, income, and expenses.
     */
    private JPanel buildSummaryPanel() {
        JPanel panel = new JPanel(new GridLayout(1, 3, 10, 10));
        panel.add(createCard("Balance", balanceLabel));
        panel.add(createCard("Total Income", incomeLabel));
        panel.add(createCard("Total Expenses", expenseLabel));
        return panel;
    }

    /**
     * Builds the transaction table panel.
     */
    private JPanel buildTablePanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
        panel.add(new JScrollPane(table), BorderLayout.CENTER);
        return panel;
    }

    /**
     * Builds the action buttons at the bottom.
     */
    private JPanel buildBottomPanel() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        panel.setBorder(BorderFactory.createEmptyBorder(0, 10, 10, 10));
        JButton addBtn = new JButton("Add");
        JButton editBtn = new JButton("Edit");
        JButton deleteBtn = new JButton("Delete");
        JButton csvBtn = new JButton("Download CSV");
        addBtn.addActionListener(e -> onAdd());
        editBtn.addActionListener(e -> onEdit());
        deleteBtn.addActionListener(e -> onDelete());
        csvBtn.addActionListener(e -> onDownloadCsv());
        panel.add(addBtn);
        panel.add(editBtn);
        panel.add(deleteBtn);
        panel.add(csvBtn);
        return panel;
    }

    /**
     * Creates the table model with non-editable cells.
     */
    private DefaultTableModel createTableModel() {
        return new DefaultTableModel(new Object[]{"Date", "Description", "Category", "Type", "Amount"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    /**
     * Configures table selection, sorting feel, and row coloring.
     */
    private void setupTable() {
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(24);
        table.setDefaultRenderer(Object.class, new AmountColorRenderer());
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    onEdit();
                }
            }
        });
    }

    /**
     * Connects filter and theme toggle actions.
     */
    private void setupActions() {
        monthFilter.addActionListener(e -> {
            if (!loadingFilter) {
                refreshData();
            }
        });
        themeToggle.addActionListener(e -> toggleTheme());
    }

    /**
     * Loads month options and selects the requested month when possible.
     */
    private void reloadMonthsAndSelect(YearMonth monthToSelect) {
        loadingFilter = true;
        try {
            monthFilter.removeAllItems();
            monthFilter.addItem(ALL_TIME);
            List<YearMonth> months = expenseDao.findAvailableMonths();
            YearMonth current = YearMonth.now();
            if (!months.contains(current)) {
                months.add(0, current);
            }
            months.sort((a, b) -> b.compareTo(a));
            List<YearMonth> unique = new ArrayList<>();
            for (YearMonth m : months) {
                if (!unique.contains(m)) {
                    unique.add(m);
                }
            }
            for (YearMonth m : unique) {
                monthFilter.addItem(m);
            }
            selectMonth(monthToSelect);
        } catch (SQLException ex) {
            showDbError("Could not load the month list.", ex);
        } finally {
            loadingFilter = false;
        }
    }

    /**
     * Selects a month in the filter, or All Time if not found.
     */
    private void selectMonth(YearMonth monthToSelect) {
        if (monthToSelect == null) {
            monthFilter.setSelectedItem(ALL_TIME);
            return;
        }
        for (int i = 0; i < monthFilter.getItemCount(); i++) {
            Object item = monthFilter.getItemAt(i);
            if (item instanceof YearMonth ym && ym.equals(monthToSelect)) {
                monthFilter.setSelectedIndex(i);
                return;
            }
        }
        monthFilter.setSelectedItem(ALL_TIME);
    }

    /**
     * Refreshes the table and summary cards based on the selected filter.
     */
    private void refreshData() {
        try {
            YearMonth selected = getSelectedMonth();
            List<Expense> expenses = expenseDao.findByMonth(selected);
            updateTable(expenses);
            updateSummary(selected);
        } catch (SQLException ex) {
            showDbError("Could not load transactions.", ex);
        }
    }

    /**
     * Returns the selected month, or null for All Time.
     */
    private YearMonth getSelectedMonth() {
        Object selected = monthFilter.getSelectedItem();
        return selected instanceof YearMonth ym ? ym : null;
    }

    /**
     * Updates the table rows with the given transactions.
     */
    private void updateTable(List<Expense> expenses) {
        currentExpenses.clear();
        currentExpenses.addAll(expenses);
        tableModel.setRowCount(0);
        for (Expense e : expenses) {
            tableModel.addRow(new Object[]{
                    e.date().toString(), e.description(), e.category(), e.type().name(),
                    String.format(Locale.US, "%.2f", e.amount())
            });
        }
    }

    /**
     * Updates balance, income, and expense summary labels.
     */
    private void updateSummary(YearMonth month) throws SQLException {
        double income = expenseDao.sumByType(month, TransactionType.INCOME);
        double expense = expenseDao.sumByType(month, TransactionType.EXPENSE);
        double balance = income - expense;
        incomeLabel.setText(String.format(Locale.US, "%.2f", income));
        expenseLabel.setText(String.format(Locale.US, "%.2f", expense));
        balanceLabel.setText(String.format(Locale.US, "%.2f", balance));
    }

    /**
     * Opens the dialog to add a new transaction.
     */
    private void onAdd() {
        ExpenseDialog dialog = new ExpenseDialog(this, null);
        dialog.setVisible(true);
        Expense result = dialog.getResult();
        if (result == null) {
            return;
        }
        try {
            expenseDao.insert(result);
            reloadMonthsAndSelect(YearMonth.from(result.date()));
            refreshData();
        } catch (SQLException ex) {
            showDbError("Could not save the transaction.", ex);
        }
    }

    /**
     * Opens the dialog to edit the selected transaction.
     */
    private void onEdit() {
        Expense selected = getSelectedExpense();
        if (selected == null) {
            JOptionPane.showMessageDialog(this, "Please select a transaction first.");
            return;
        }
        ExpenseDialog dialog = new ExpenseDialog(this, selected);
        dialog.setVisible(true);
        Expense result = dialog.getResult();
        if (result == null) {
            return;
        }
        try {
            expenseDao.update(result);
            reloadMonthsAndSelect(YearMonth.from(result.date()));
            refreshData();
        } catch (SQLException ex) {
            showDbError("Could not update the transaction.", ex);
        }
    }

    /**
     * Deletes the selected transaction after confirmation.
     */
    private void onDelete() {
        Expense selected = getSelectedExpense();
        if (selected == null) {
            JOptionPane.showMessageDialog(this, "Please select a transaction to delete.");
            return;
        }
        int choice = JOptionPane.showConfirmDialog(this,
                "Delete this transaction?\n" + selected.description(),
                "Confirm delete", JOptionPane.YES_NO_OPTION);
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            expenseDao.delete(selected.id());
            YearMonth keep = getSelectedMonth();
            reloadMonthsAndSelect(keep == null ? null : keep);
            refreshData();
        } catch (SQLException ex) {
            showDbError("Could not delete the transaction.", ex);
        }
    }

    /**
     * Exports the currently shown transactions to a CSV file.
     */
    private void onDownloadCsv() {
        if (currentExpenses.isEmpty()) {
            JOptionPane.showMessageDialog(this, "There are no transactions to export.");
            return;
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("expenses.csv"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        try {
            Path file = chooser.getSelectedFile().toPath();
            csvExporter.export(currentExpenses, file);
            JOptionPane.showMessageDialog(this, "CSV saved to:\n" + file);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Could not save the CSV file.\n" + ex.getMessage(),
                    "Export error", JOptionPane.ERROR_MESSAGE);
        }
    }

    /**
     * Returns the currently selected transaction from the table.
     */
    private Expense getSelectedExpense() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= currentExpenses.size()) {
            return null;
        }
        return currentExpenses.get(row);
    }

    /**
     * Shows a friendly database error message.
     */
    private void showDbError(String message, SQLException ex) {
        JOptionPane.showMessageDialog(this, message + "\n" + ex.getMessage(),
                "Database error", JOptionPane.ERROR_MESSAGE);
    }

    /**
     * Creates a label used inside a summary card.
     */
    private static JLabel createCardLabel() {
        JLabel label = new JLabel("0.00", SwingConstants.CENTER);
        label.setFont(label.getFont().deriveFont(18f));
        return label;
    }

    /**
     * Creates a titled summary card panel.
     */
    private JPanel createCard(String title, JLabel valueLabel) {
        JPanel card = new JPanel(new BorderLayout());
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Color.GRAY),
                BorderFactory.createEmptyBorder(8, 8, 8, 8)));
        JLabel titleLabel = new JLabel(title, SwingConstants.CENTER);
        card.add(titleLabel, BorderLayout.NORTH);
        card.add(valueLabel, BorderLayout.CENTER);
        return card;
    }

    /**
     * Applies the saved theme preference when the window opens.
     */
    private void applySavedTheme() {
        boolean dark = prefs.getBoolean(PREF_DARK, false);
        themeToggle.setSelected(dark);
        applyTheme(dark);
    }

    /**
     * Toggles between light and dark theme and remembers the choice.
     */
    private void toggleTheme() {
        boolean dark = themeToggle.isSelected();
        prefs.putBoolean(PREF_DARK, dark);
        applyTheme(dark);
    }

    /**
     * Applies basic light or dark colors to the app components.
     */
    private void applyTheme(boolean dark) {
        Color bg = dark ? new Color(45, 45, 48) : UIManager.getColor("Panel.background");
        Color fg = dark ? new Color(230, 230, 230) : Color.BLACK;
        Color fieldBg = dark ? new Color(60, 63, 65) : Color.WHITE;
        setComponentTheme(getContentPane(), bg, fg, fieldBg);
        table.setBackground(fieldBg);
        table.setForeground(fg);
        table.setGridColor(dark ? Color.DARK_GRAY : Color.LIGHT_GRAY);
        table.setSelectionBackground(dark ? new Color(75, 110, 175) : table.getSelectionBackground());
        table.setSelectionForeground(Color.WHITE);
        SwingUtilities.updateComponentTreeUI(this);
        repaint();
    }

    /**
     * Recursively applies theme colors to components.
     */
    private void setComponentTheme(Component comp, Color bg, Color fg, Color fieldBg) {
        if (comp instanceof JPanel || comp instanceof JScrollPane) {
            comp.setBackground(bg);
            comp.setForeground(fg);
        }
        if (comp instanceof JLabel || comp instanceof JButton || comp instanceof JToggleButton) {
            comp.setForeground(fg);
            if (!(comp instanceof JButton) && !(comp instanceof JToggleButton)) {
                comp.setBackground(bg);
            }
        }
        if (comp instanceof JComboBox<?> box) {
            box.setBackground(fieldBg);
            box.setForeground(fg);
        }
        if (comp instanceof java.awt.Container container) {
            for (Component child : container.getComponents()) {
                setComponentTheme(child, bg, fg, fieldBg);
            }
        }
    }

    /**
     * Colors income rows green and expense rows red in the table.
     */
    private class AmountColorRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            if (isSelected) {
                return c;
            }
            String type = String.valueOf(table.getValueAt(row, 3));
            if (TransactionType.INCOME.name().equals(type)) {
                c.setForeground(new Color(0, 128, 0));
            } else if (TransactionType.EXPENSE.name().equals(type)) {
                c.setForeground(new Color(180, 0, 0));
            } else {
                c.setForeground(table.getForeground());
            }
            c.setBackground(table.getBackground());
            return c;
        }
    }
}
