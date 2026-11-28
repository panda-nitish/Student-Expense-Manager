package com.tracker.ui;

import com.tracker.dao.DatabaseHelper;
import com.tracker.dao.ExpenseDAO;
import com.tracker.exception.DatabaseException;
import com.tracker.exception.InvalidAmountException;
import com.tracker.model.*;
import com.tracker.service.AlertThread;
import com.tracker.service.BudgetManager;
import com.tracker.service.ExpenseManager;
import com.tracker.util.FileExporter;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.chart.PieChart;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/**
 * Personal Expense & Budget Tracker - Simplified Student Desktop App
 * Fully implements the 4-tier architecture in a clean, easy-to-understand layout.
 */
public class Main extends Application {

    // --- Business Logic & Services ---
    private ExpenseDAO expenseDAO;
    private ExpenseManager expenseManager;
    private BudgetManager budgetManager;
    private AlertThread alertThread;

    // --- UI Elements ---
    private Label lblBudget;
    private Label lblSpent;
    private Label lblRemaining;
    private VBox cardRemaining;
    private PieChart pieChart;
    private TableView<Expense> tableView;
    private Label lblAlertStatus;

    // Form inputs
    private TextField txtTitle;
    private TextField txtAmount;
    private ComboBox<Category> cbCategory;
    private ComboBox<String> cbType;

    private ObservableList<PieChart.Data> pieData = FXCollections.observableArrayList();
    private ObservableList<Expense> tableData = FXCollections.observableArrayList();

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage stage) {
        stage.setTitle("Student Expense & Budget Tracker");

        // 1. Initialize Services
        initServices();

        // 2. Root Layout: BorderPane
        BorderPane root = new BorderPane();
        root.setTop(createMenuBar(stage));

        // 3. Center Content: VBox
        VBox centerBox = new VBox(15);
        centerBox.setPadding(new Insets(15));
        centerBox.setStyle("-fx-background-color: #f8f9fa;");

        // Header: "Hello, Student!" + Date
        VBox header = createHeader();

        // Stats Cards: Budget, Spent, Remaining
        HBox statsCards = createStatsCards();

        // Middle: Add Expense Form (Left) + Category PieChart (Right)
        HBox middleSection = new HBox(15);
        VBox formCard = createAddExpenseForm();
        VBox chartCard = createPieChartCard();
        HBox.setHgrow(formCard, Priority.ALWAYS);
        HBox.setHgrow(chartCard, Priority.ALWAYS);
        middleSection.getChildren().addAll(formCard, chartCard);

        // Bottom: Recent Transactions Table
        VBox tableCard = createTableCard();
        VBox.setVgrow(tableCard, Priority.ALWAYS);

        // Live Multithreaded Alert Banner at bottom
        lblAlertStatus = new Label("System ready. Monitoring budget...");
        lblAlertStatus.setPadding(new Insets(6, 12, 6, 12));
        lblAlertStatus.setMaxWidth(Double.MAX_VALUE);
        lblAlertStatus.setStyle("-fx-background-color: #2c3e50; -fx-text-fill: white; -fx-font-weight: bold;");

        centerBox.getChildren().addAll(header, statsCards, middleSection, tableCard);
        
        ScrollPane scrollPane = new ScrollPane(centerBox);
        scrollPane.setFitToWidth(true);
        root.setCenter(scrollPane);
        root.setBottom(lblAlertStatus);

        // 4. Initial Data Load & Thread start
        refreshUI();
        startAlertThread();

        Scene scene = new Scene(root, 900, 680);
        stage.setScene(scene);
        stage.setOnCloseRequest(e -> {
            if (alertThread != null) alertThread.stopMonitoring();
            Platform.exit();
        });
        stage.show();
    }

    private void initServices() {
        expenseDAO = new DatabaseHelper();
        expenseManager = new ExpenseManager(expenseDAO);
        budgetManager = new BudgetManager(1500.00); // Default student budget: $1500

        try {
            expenseManager.loadExpenses();
            budgetManager.updateSpent(expenseManager.getTotalSpent());
        } catch (DatabaseException e) {
            System.err.println("Database load error: " + e.getMessage());
        }
    }

    private void startAlertThread() {
        alertThread = new AlertThread(budgetManager, alertMsg -> {
            // Safe UI update from background thread via Platform.runLater
            lblAlertStatus.setText(alertMsg);
            if (alertMsg.startsWith("CRITICAL")) {
                lblAlertStatus.setStyle("-fx-background-color: #e74c3c; -fx-text-fill: white; -fx-font-weight: bold;");
            } else if (alertMsg.startsWith("WARNING")) {
                lblAlertStatus.setStyle("-fx-background-color: #f39c12; -fx-text-fill: white; -fx-font-weight: bold;");
            } else {
                lblAlertStatus.setStyle("-fx-background-color: #27ae60; -fx-text-fill: white; -fx-font-weight: bold;");
            }
        });
        alertThread.start();
    }

    // --- Header Section ---
    private VBox createHeader() {
        VBox box = new VBox(2);
        Label title = new Label("Hello, Student!");
        title.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: #2c3e50;");

        String today = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, MMMM dd, yyyy"));
        Label date = new Label("Today is " + today);
        date.setStyle("-fx-font-size: 13px; -fx-text-fill: #7f8c8d;");

        box.getChildren().addAll(title, date);
        return box;
    }

    // --- Stats Cards: Total Budget, Total Spent, Remaining Balance ---
    private HBox createStatsCards() {
        HBox box = new HBox(12);

        lblBudget = new Label("$0.00");
        lblBudget.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #27ae60;");
        VBox cardBudget = makeCard("Total Budget", lblBudget, "#e8f8f0", "#27ae60");

        lblSpent = new Label("$0.00");
        lblSpent.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #2980b9;");
        VBox cardSpent = makeCard("Total Spent", lblSpent, "#ebf5fb", "#2980b9");

        lblRemaining = new Label("$0.00");
        lblRemaining.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #27ae60;");
        cardRemaining = makeCard("Remaining Balance", lblRemaining, "#e8f8f0", "#27ae60");

        HBox.setHgrow(cardBudget, Priority.ALWAYS);
        HBox.setHgrow(cardSpent, Priority.ALWAYS);
        HBox.setHgrow(cardRemaining, Priority.ALWAYS);

        box.getChildren().addAll(cardBudget, cardSpent, cardRemaining);
        return box;
    }

    private VBox makeCard(String title, Label valLabel, String bg, String border) {
        VBox card = new VBox(4);
        card.setPadding(new Insets(12, 16, 12, 16));
        card.setStyle(String.format("-fx-background-color: %s; -fx-border-color: %s; -fx-border-radius: 6px; -fx-background-radius: 6px;", bg, border));
        Label t = new Label(title);
        t.setStyle("-fx-font-size: 12px; -fx-text-fill: #555; -fx-font-weight: bold;");
        card.getChildren().addAll(t, valLabel);
        return card;
    }

    // --- Add Expense Form ---
    private VBox createAddExpenseForm() {
        VBox card = new VBox(10);
        card.setPadding(new Insets(14));
        card.setStyle("-fx-background-color: white; -fx-border-color: #ddd; -fx-border-radius: 6px; -fx-background-radius: 6px;");

        Label heading = new Label("Add New Expense");
        heading.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #2c3e50;");

        txtTitle = new TextField();
        txtTitle.setPromptText("Expense name (e.g. Books, Lunch)");

        txtAmount = new TextField();
        txtAmount.setPromptText("Amount ($)");

        cbCategory = new ComboBox<>(FXCollections.observableArrayList(Category.values()));
        cbCategory.getSelectionModel().selectFirst();
        cbCategory.setMaxWidth(Double.MAX_VALUE);

        cbType = new ComboBox<>(FXCollections.observableArrayList("One-Time", "Recurring (Monthly)"));
        cbType.getSelectionModel().selectFirst();
        cbType.setMaxWidth(Double.MAX_VALUE);

        Button btnAdd = new Button("Add Expense");
        btnAdd.setMaxWidth(Double.MAX_VALUE);
        btnAdd.setStyle("-fx-background-color: #27ae60; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 8px;");

        // EventHandler<ActionEvent> for adding an expense
        btnAdd.setOnAction(e -> handleAddExpense());

        card.getChildren().addAll(heading, new Label("Title:"), txtTitle,
                new Label("Amount ($):"), txtAmount,
                new Label("Category:"), cbCategory,
                new Label("Type:"), cbType,
                btnAdd);
        return card;
    }

    // --- Pie Chart Card ---
    private VBox createPieChartCard() {
        VBox card = new VBox(8);
        card.setPadding(new Insets(14));
        card.setStyle("-fx-background-color: white; -fx-border-color: #ddd; -fx-border-radius: 6px; -fx-background-radius: 6px;");

        Label heading = new Label("Spending Breakdown by Category");
        heading.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #2c3e50;");

        pieChart = new PieChart(pieData);
        pieChart.setPrefHeight(230);
        pieChart.setLegendVisible(true);

        card.getChildren().addAll(heading, pieChart);
        return card;
    }

    // --- Table Card (Recent Expenses) ---
    private VBox createTableCard() {
        VBox card = new VBox(8);
        card.setPadding(new Insets(14));
        card.setStyle("-fx-background-color: white; -fx-border-color: #ddd; -fx-border-radius: 6px; -fx-background-radius: 6px;");

        Label heading = new Label("Recent Transactions");
        heading.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #2c3e50;");

        tableView = new TableView<>(tableData);
        tableView.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tableView.setPrefHeight(180);

        TableColumn<Expense, String> colDate = new TableColumn<>("Date");
        colDate.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getDate().toString()));

        TableColumn<Expense, String> colTitle = new TableColumn<>("Title");
        colTitle.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getTitle()));

        TableColumn<Expense, String> colCategory = new TableColumn<>("Category");
        colCategory.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCategory().getDisplayName()));

        TableColumn<Expense, String> colType = new TableColumn<>("Type");
        colType.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getExpenseType()));

        TableColumn<Expense, String> colAmount = new TableColumn<>("Amount");
        colAmount.setCellValueFactory(c -> new SimpleStringProperty(String.format("$%.2f", c.getValue().getAmount())));

        tableView.getColumns().addAll(colDate, colTitle, colCategory, colType, colAmount);
        card.getChildren().addAll(heading, tableView);
        return card;
    }

    // --- MenuBar (Export / Exit) ---
    private MenuBar createMenuBar(Stage stage) {
        MenuBar bar = new MenuBar();
        Menu fileMenu = new Menu("File");

        MenuItem exportItem = new MenuItem("Export Report (.txt)");
        exportItem.setOnAction(e -> handleExport(stage));

        MenuItem exitItem = new MenuItem("Exit");
        exitItem.setOnAction(e -> {
            if (alertThread != null) alertThread.stopMonitoring();
            Platform.exit();
        });

        fileMenu.getItems().addAll(exportItem, new SeparatorMenuItem(), exitItem);

        Menu budgetMenu = new Menu("Budget");
        MenuItem changeBudgetItem = new MenuItem("Set Monthly Budget Limit");
        changeBudgetItem.setOnAction(e -> {
            TextInputDialog dlg = new TextInputDialog(String.format("%.2f", budgetManager.getBudget().getTotalLimit()));
            dlg.setTitle("Set Budget");
            dlg.setHeaderText("Enter your new budget limit ($):");
            dlg.showAndWait().ifPresent(input -> {
                try {
                    double limit = Double.parseDouble(input.trim());
                    budgetManager.updateLimit(limit);
                    refreshUI();
                } catch (Exception ex) {
                    showError("Please enter a valid positive number.");
                }
            });
        });
        budgetMenu.getItems().add(changeBudgetItem);

        bar.getMenus().addAll(fileMenu, budgetMenu);
        return bar;
    }

    // --- Action: Add Expense ---
    private void handleAddExpense() {
        String title = txtTitle.getText().trim();
        String amountStr = txtAmount.getText().trim();
        Category cat = cbCategory.getValue();
        boolean isRecurring = cbType.getValue().contains("Recurring");

        if (title.isEmpty() || amountStr.isEmpty()) {
            showError("Please enter both title and amount.");
            return;
        }

        try {
            double amount = Double.parseDouble(amountStr);

            // Polymorphic instantiation (OneTime vs Recurring)
            Expense expense = isRecurring
                    ? new RecurringExpense(title, amount, cat, LocalDate.now(), "Monthly")
                    : new OneTimeExpense(title, amount, cat, LocalDate.now(), "Standard");

            // Business Logic validation & persistence
            expenseManager.addExpense(expense);
            budgetManager.updateSpent(expenseManager.getTotalSpent());

            // Clear inputs
            txtTitle.clear();
            txtAmount.clear();

            refreshUI();
            if (alertThread != null) alertThread.triggerImmediateCheck();

        } catch (NumberFormatException e) {
            showError("Amount must be a numeric value.");
        } catch (InvalidAmountException e) {
            showError("Invalid Amount: " + e.getMessage());
        } catch (DatabaseException e) {
            showError("Database Error: " + e.getMessage());
        }
    }

    // --- Action: Export to .txt using FileExporter (FileOutputStream) ---
    private void handleExport(Stage stage) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Save Expense Report");
        chooser.setInitialFileName("expenses_report.txt");
        File file = chooser.showSaveDialog(stage);

        if (file != null) {
            try {
                FileExporter.exportToTextFile(expenseManager.getExpenseList(), budgetManager.getBudget(), file);
                Alert a = new Alert(Alert.AlertType.INFORMATION, "Report exported successfully!", ButtonType.OK);
                a.showAndWait();
            } catch (IOException e) {
                showError("Export failed: " + e.getMessage());
            }
        }
    }

    // --- Synchronize UI with Collections & Services ---
    private void refreshUI() {
        double budget = budgetManager.getBudget().getTotalLimit();
        double spent = expenseManager.getTotalSpent();
        double remaining = budget - spent;

        lblBudget.setText(String.format("$%.2f", budget));
        lblSpent.setText(String.format("$%.2f", spent));

        if (remaining < 0) {
            lblRemaining.setText(String.format("-$%.2f", Math.abs(remaining)));
            lblRemaining.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #e74c3c;");
            cardRemaining.setStyle("-fx-background-color: #fdebd0; -fx-border-color: #e74c3c; -fx-border-radius: 6px; -fx-background-radius: 6px;");
        } else {
            lblRemaining.setText(String.format("$%.2f", remaining));
            lblRemaining.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #27ae60;");
            cardRemaining.setStyle("-fx-background-color: #e8f8f0; -fx-border-color: #27ae60; -fx-border-radius: 6px; -fx-background-radius: 6px;");
        }

        // Refresh PieChart from HashMap<Category, Double>
        pieData.clear();
        Map<Category, Double> map = expenseManager.getCategoryTotalsMap();
        for (Map.Entry<Category, Double> entry : map.entrySet()) {
            if (entry.getValue() > 0) {
                pieData.add(new PieChart.Data(entry.getKey().getDisplayName() + " ($" + String.format("%.0f", entry.getValue()) + ")", entry.getValue()));
            }
        }

        // Refresh TableView (Last transactions)
        tableData.clear();
        List<Expense> all = expenseManager.getExpenseList();
        int max = Math.min(5, all.size());
        if (max > 0) {
            tableData.addAll(all.subList(0, max));
        }
    }

    private void showError(String msg) {
        Alert alert = new Alert(Alert.AlertType.ERROR, msg, ButtonType.OK);
        alert.setHeaderText(null);
        alert.showAndWait();
    }
}
