package com.tracker.ui;

import com.tracker.model.Category;
import com.tracker.model.Expense;
import com.tracker.service.BudgetManager;
import com.tracker.service.ExpenseManager;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.event.EventHandler;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.chart.PieChart;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * ============================================================================
 * SYLLABUS COMPLIANCE & OBJECT-ORIENTED DESIGN HIGHLIGHTS:
 * 1. LAYOUT MANAGERS:
 *    - BorderPane (Root container separating Left Navigation and Center Content).
 *    - VBox (Vertical layout for sidebar, header, and main scrollable content).
 *    - HBox (Horizontal arrangement for Stats Cards and side-by-side elements).
 *
 * 2. COLLECTIONS FRAMEWORK:
 *    - HashMap: Used in ExpenseManager to map Category -> Double for aggregated totals.
 *    - ArrayList / List: Used to fetch and slice the last 5 transactions (subList).
 *    - ObservableList: JavaFX collection used to bind data to PieChart and TableView.
 *
 * 3. EVENT DRIVEN PROGRAMMING:
 *    - EventHandler<ActionEvent>: Applied on Sidebar Navigation Buttons for user interaction.
 *
 * 4. OOP & POLYMORPHISM:
 *    - TableView<Expense> operates on the polymorphic abstract base class 'Expense',
 *      seamlessly handling both OneTimeExpense and RecurringExpense objects.
 * ============================================================================
 */
public class DashboardView extends BorderPane {

    // Dependencies (Business Logic Layer)
    private final ExpenseManager expenseManager;
    private final BudgetManager budgetManager;

    // UI Components for Dynamic Updates
    private Label totalBudgetAmountLabel;
    private Label totalSpentAmountLabel;
    private Label remainingBalanceAmountLabel;
    private VBox remainingCard;
    private PieChart categoryPieChart;
    private TableView<Expense> recentTransactionsTable;
    private ObservableList<PieChart.Data> pieChartObservableData;
    private ObservableList<Expense> tableObservableData;

    // Optional navigation callback to communicate with parent window
    private Consumer<String> navigationHandler;

    /**
     * Constructor receives business logic services according to layered architecture.
     *
     * @param expenseManager service providing expense data and category totals
     * @param budgetManager service providing budget calculations and limits
     */
    public DashboardView(ExpenseManager expenseManager, BudgetManager budgetManager) {
        this.expenseManager = expenseManager;
        this.budgetManager = budgetManager;

        // Initialize UI collections
        this.pieChartObservableData = FXCollections.observableArrayList();
        this.tableObservableData = FXCollections.observableArrayList();

        // 1. Setup Root Layout (BorderPane)
        initializeLayout();

        // 2. Fetch and render data from services
        refreshData();
    }

    /**
     * Builds the complete BorderPane structure with Left Sidebar and Center Content.
     */
    private void initializeLayout() {
        // --- 1. LEFT: Sidebar Navigation (VBox) ---
        VBox sidebar = createSidebar();
        this.setLeft(sidebar);

        // --- 2. CENTER: Main Content Area (VBox inside a ScrollPane) ---
        VBox centerContent = new VBox(20);
        centerContent.setPadding(new Insets(25));
        centerContent.setStyle("-fx-background-color: #f4f6f9;");

        // Section A: Header
        VBox headerBox = createHeaderSection();

        // Section B: Stats Cards (HBox)
        HBox statsCardsBox = createStatsCardsSection();

        // Section C: Split Content (PieChart on Left, Recent Transactions on Right)
        HBox middleSection = createMiddleDataSection();

        // Assemble center content
        centerContent.getChildren().addAll(headerBox, statsCardsBox, middleSection);

        // Wrap in ScrollPane to ensure student-friendly desktop responsiveness
        ScrollPane scrollPane = new ScrollPane(centerContent);
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle("-fx-background-color: transparent; -fx-background: #f4f6f9;");

        this.setCenter(scrollPane);
    }

    /**
     * Creates the Left Navigation Sidebar with navigation buttons.
     * Demonstrates: VBox layout, Button styling, and EventHandler<ActionEvent>.
     */
    private VBox createSidebar() {
        VBox sidebar = new VBox(15);
        sidebar.setPadding(new Insets(25, 15, 25, 15));
        sidebar.setPrefWidth(210);
        sidebar.setStyle("-fx-background-color: #2c3e50;"); // Student-friendly dark blue sidebar

        Label appTitle = new Label("Student Expense\nTracker");
        appTitle.setStyle("-fx-text-fill: #ecf0f1; -fx-font-size: 16px; -fx-font-weight: bold; -fx-text-alignment: center;");
        appTitle.setMaxWidth(Double.MAX_VALUE);
        appTitle.setAlignment(Pos.CENTER);

        Separator separator = new Separator();
        separator.setStyle("-fx-background-color: #34495e;");

        // Navigation Buttons
        Button btnDashboard = createNavButton("📊  Dashboard", true);
        Button btnAddExpense = createNavButton("➕  Add Expense", false);
        Button btnHistory = createNavButton("📜  View History", false);

        // Syllabus Concept: Event Handlers (EventHandler<ActionEvent>)
        btnDashboard.setOnAction(new EventHandler<ActionEvent>() {
            @Override
            public void handle(ActionEvent event) {
                if (navigationHandler != null) {
                    navigationHandler.accept("DASHBOARD");
                }
            }
        });

        btnAddExpense.setOnAction(new EventHandler<ActionEvent>() {
            @Override
            public void handle(ActionEvent event) {
                if (navigationHandler != null) {
                    navigationHandler.accept("ADD_EXPENSE");
                }
            }
        });

        btnHistory.setOnAction(new EventHandler<ActionEvent>() {
            @Override
            public void handle(ActionEvent event) {
                if (navigationHandler != null) {
                    navigationHandler.accept("VIEW_HISTORY");
                }
            }
        });

        sidebar.getChildren().addAll(appTitle, separator, btnDashboard, btnAddExpense, btnHistory);
        return sidebar;
    }

    private Button createNavButton(String text, boolean isActive) {
        Button btn = new Button(text);
        btn.setMaxWidth(Double.MAX_VALUE);
        btn.setAlignment(Pos.CENTER_LEFT);
        btn.setPadding(new Insets(10, 15, 10, 15));

        if (isActive) {
            btn.setStyle("-fx-background-color: #3498db; -fx-text-fill: white; -fx-font-size: 13px; -fx-font-weight: bold; -fx-background-radius: 6px;");
        } else {
            btn.setStyle("-fx-background-color: transparent; -fx-text-fill: #bdc3c7; -fx-font-size: 13px; -fx-background-radius: 6px;");
            btn.setOnMouseEntered(e -> btn.setStyle("-fx-background-color: #34495e; -fx-text-fill: white; -fx-font-size: 13px; -fx-background-radius: 6px;"));
            btn.setOnMouseExited(e -> btn.setStyle("-fx-background-color: transparent; -fx-text-fill: #bdc3c7; -fx-font-size: 13px; -fx-background-radius: 6px;"));
        }
        return btn;
    }

    /**
     * Creates Header Section:
     * - Large Label saying "Hello, Student!"
     * - Current date formatted with java.time.LocalDate.now()
     */
    private VBox createHeaderSection() {
        VBox headerBox = new VBox(4);

        Label welcomeLabel = new Label("Hello, Student!");
        welcomeLabel.setStyle("-fx-font-size: 24px; -fx-font-weight: bold; -fx-text-fill: #2c3e50;");

        // Syllabus Concept: Java 8+ Date and Time API (java.time.LocalDate)
        LocalDate today = LocalDate.now();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("EEEE, MMMM dd, yyyy");
        Label dateLabel = new Label("Today is " + today.format(formatter));
        dateLabel.setStyle("-fx-font-size: 13px; -fx-text-fill: #7f8c8d;");

        headerBox.getChildren().addAll(welcomeLabel, dateLabel);
        return headerBox;
    }

    /**
     * Creates Stats Cards Section (HBox at the top of Center):
     * - Card 1: Total Budget (Green theme)
     * - Card 2: Total Spent (Blue theme)
     * - Card 3: Remaining Balance (Green, or Red if negative)
     */
    private HBox createStatsCardsSection() {
        HBox cardsBox = new HBox(15);
        cardsBox.setAlignment(Pos.CENTER);

        // Card 1: Total Budget
        totalBudgetAmountLabel = new Label("$0.00");
        totalBudgetAmountLabel.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: #27ae60;");
        VBox budgetCard = createCard("Total Budget", totalBudgetAmountLabel, "#e8f8f0", "#27ae60");

        // Card 2: Total Spent
        totalSpentAmountLabel = new Label("$0.00");
        totalSpentAmountLabel.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: #2980b9;");
        VBox spentCard = createCard("Total Spent", totalSpentAmountLabel, "#ebf5fb", "#2980b9");

        // Card 3: Remaining Balance
        remainingBalanceAmountLabel = new Label("$0.00");
        remainingBalanceAmountLabel.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: #27ae60;");
        remainingCard = createCard("Remaining Balance", remainingBalanceAmountLabel, "#e8f8f0", "#27ae60");

        // Ensure all cards expand equally across available width
        HBox.setHgrow(budgetCard, Priority.ALWAYS);
        HBox.setHgrow(spentCard, Priority.ALWAYS);
        HBox.setHgrow(remainingCard, Priority.ALWAYS);

        cardsBox.getChildren().addAll(budgetCard, spentCard, remainingCard);
        return cardsBox;
    }

    private VBox createCard(String title, Label valueLabel, String bgColor, String borderColor) {
        VBox card = new VBox(6);
        card.setPadding(new Insets(16, 20, 16, 20));
        card.setStyle(String.format(
                "-fx-background-color: %s; -fx-border-color: %s; -fx-border-width: 1px; -fx-border-radius: 8px; -fx-background-radius: 8px;",
                bgColor, borderColor));

        Label titleLabel = new Label(title);
        titleLabel.setStyle("-fx-font-size: 13px; -fx-text-fill: #555555; -fx-font-weight: 600;");

        card.getChildren().addAll(titleLabel, valueLabel);
        return card;
    }

    /**
     * Middle and Bottom Sections combined into a clean desktop view:
     * - PieChart for "Spending Breakdown by Category"
     * - TableView for "Recent Transactions" (Last 5 Expenses)
     */
    private HBox createMiddleDataSection() {
        HBox middleBox = new HBox(20);

        // 1. PieChart Container (Middle/Left)
        VBox chartContainer = new VBox(10);
        chartContainer.setPadding(new Insets(15));
        chartContainer.setStyle("-fx-background-color: white; -fx-background-radius: 8px; -fx-border-color: #e0e0e0; -fx-border-radius: 8px;");

        Label chartHeader = new Label("Spending Breakdown by Category");
        chartHeader.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: #2c3e50;");

        categoryPieChart = new PieChart(pieChartObservableData);
        categoryPieChart.setLabelsVisible(true);
        categoryPieChart.setLegendVisible(true);
        categoryPieChart.setPrefHeight(320);

        chartContainer.getChildren().addAll(chartHeader, categoryPieChart);
        HBox.setHgrow(chartContainer, Priority.ALWAYS);

        // 2. Recent Transactions Table Container (Middle/Right)
        VBox tableContainer = new VBox(10);
        tableContainer.setPadding(new Insets(15));
        tableContainer.setStyle("-fx-background-color: white; -fx-background-radius: 8px; -fx-border-color: #e0e0e0; -fx-border-radius: 8px;");

        Label tableHeader = new Label("Recent Transactions (Last 5)");
        tableHeader.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: #2c3e50;");

        recentTransactionsTable = createRecentTransactionsTable();
        tableContainer.getChildren().addAll(tableHeader, recentTransactionsTable);
        HBox.setHgrow(tableContainer, Priority.ALWAYS);

        middleBox.getChildren().addAll(chartContainer, tableContainer);
        return middleBox;
    }

    /**
     * Builds the TableView<Expense> configured with columns for Date, Category, and Amount.
     * Demonstrates Syllabus Concepts:
     * - TableView<Expense> and TableColumn
     * - SimpleStringProperty cell value factories
     * - Formatting currency
     */
    private TableView<Expense> createRecentTransactionsTable() {
        TableView<Expense> table = new TableView<>(tableObservableData);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setPrefHeight(320);
        table.setPlaceholder(new Label("No recent expenses logged yet."));

        // Column 1: Date
        TableColumn<Expense, String> dateCol = new TableColumn<>("Date");
        dateCol.setCellValueFactory(cellData ->
                new SimpleStringProperty(cellData.getValue().getDate().toString()));
        dateCol.setPrefWidth(90);

        // Column 2: Category
        TableColumn<Expense, String> categoryCol = new TableColumn<>("Category");
        categoryCol.setCellValueFactory(cellData ->
                new SimpleStringProperty(cellData.getValue().getCategory().getDisplayName()));
        categoryCol.setPrefWidth(120);

        // Column 3: Amount
        TableColumn<Expense, String> amountCol = new TableColumn<>("Amount");
        amountCol.setCellValueFactory(cellData ->
                new SimpleStringProperty(String.format("$%.2f", cellData.getValue().getAmount())));
        amountCol.setPrefWidth(80);

        table.getColumns().addAll(dateCol, categoryCol, amountCol);
        return table;
    }

    /**
     * Dynamically fetches data from ExpenseManager and BudgetManager and refreshes the UI.
     * Demonstrates:
     * - HashMap retrieval: expenseManager.getCategoryTotalsMap()
     * - Collections slicing: fetching last 5 records from List<Expense>
     * - ObservableList binding to update UI controls
     */
    public void refreshData() {
        // --- A. Refresh Stats Cards ---
        double totalBudget = budgetManager.getBudget().getTotalLimit();
        double totalSpent = expenseManager.getTotalSpent();
        double remainingBalance = totalBudget - totalSpent;

        totalBudgetAmountLabel.setText(String.format("$%.2f", totalBudget));
        totalSpentAmountLabel.setText(String.format("$%.2f", totalSpent));

        if (remainingBalance < 0) {
            // Negative remaining balance: turns red to indicate deficit
            remainingBalanceAmountLabel.setText(String.format("-$%.2f", Math.abs(remainingBalance)));
            remainingBalanceAmountLabel.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: #c0392b;");
            remainingCard.setStyle("-fx-background-color: #fdebd0; -fx-border-color: #e74c3c; -fx-border-width: 1px; -fx-border-radius: 8px; -fx-background-radius: 8px;");
        } else {
            // Healthy remaining balance: green
            remainingBalanceAmountLabel.setText(String.format("$%.2f", remainingBalance));
            remainingBalanceAmountLabel.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: #27ae60;");
            remainingCard.setStyle("-fx-background-color: #e8f8f0; -fx-border-color: #27ae60; -fx-border-width: 1px; -fx-border-radius: 8px; -fx-background-radius: 8px;");
        }

        // --- B. Refresh PieChart (Using HashMap from ExpenseManager) ---
        // Syllabus Concept: HashMap<Category, Double> traversal using entrySet()
        pieChartObservableData.clear();
        Map<Category, Double> categoryTotals = expenseManager.getCategoryTotalsMap();
        for (Map.Entry<Category, Double> entry : categoryTotals.entrySet()) {
            if (entry.getValue() > 0) {
                String sliceName = entry.getKey().getDisplayName() + " ($" + String.format("%.2f", entry.getValue()) + ")";
                pieChartObservableData.add(new PieChart.Data(sliceName, entry.getValue()));
            }
        }

        // --- C. Refresh Recent Transactions TableView (Last 5 Expenses) ---
        // Syllabus Concept: List<Expense> subList slicing
        tableObservableData.clear();
        List<Expense> allExpenses = expenseManager.getExpenseList();
        int maxItemsToShow = Math.min(5, allExpenses.size());
        if (maxItemsToShow > 0) {
            List<Expense> recentFive = allExpenses.subList(0, maxItemsToShow);
            tableObservableData.addAll(recentFive);
        }
    }

    /**
     * Sets a listener callback for the sidebar navigation buttons.
     * E.g. parent Main.java can listen and switch screens when "Add Expense" is clicked.
     */
    public void setNavigationHandler(Consumer<String> navigationHandler) {
        this.navigationHandler = navigationHandler;
    }
}
