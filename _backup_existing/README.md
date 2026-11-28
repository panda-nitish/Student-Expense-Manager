# Personal Expense & Budget Tracker

A modular, layered desktop application built with **JavaFX**, **JDBC (SQLite)**, **Multithreading**, and classic **Object-Oriented Design Patterns** based on the following system architecture:

```text
┌──────────────────────────────────────────────────────────┐
│               PRESENTATION LAYER (JavaFX)                 │
│  Main.java (extends Application)                          │
│  ┌──────────────┐ ┌──────────────┐ ┌─────────────────┐   │
│  │ Dashboard    │ │ Add Expense  │ │ History View    │   │
│  │ (Label,      │ │ (TextField,  │ │ (TableView)     │   │
│  │  PieChart)   │ │  ComboBox)   │ │                 │   │
│  └──────────────┘ └──────────────┘ └─────────────────┘   │
│  MenuBar -> Menu -> MenuItem (Export / Exit)              │
└───────────────────────────┬──────────────────────────────┘
                            │ EventHandler<ActionEvent>
┌───────────────────────────▼──────────────────────────────┐
│               BUSINESS LOGIC & THREADS                    │
│  ┌────────────────┐ ┌───────────────┐ ┌───────────────┐  │
│  │ ExpenseManager │ │ BudgetManager │ │ AlertThread   │  │
│  │ (ArrayList +   │ │ (Calculates % │ │ (extends      │  │
│  │  HashMap)      │ │  used)        │ │  Thread; calls│  │
│  │                │ │               │ │  Platform.    │  │
│  │                │ │               │ │  runLater)    │  │
│  └────────────────┘ └───────────────┘ └───────────────┘  │
│  Custom Exceptions: InvalidAmountException,               │
│                     DatabaseException                     │
└───────────────────────────┬──────────────────────────────┘
                            │ via ExpenseDAO (Interface)
┌───────────────────────────▼──────────────────────────────┐
│               DATA ACCESS LAYER (JDBC & I/O)              │
│  ┌──────────────────────────┐ ┌───────────────────────┐   │
│  │ DBConnection (Singleton) │ │ FileExporter (I/O)    │   │
│  │ - getConnection()        │ │ - FileOutputStream    │   │
│  └────────────┬─────────────┘ │ - Saves to .txt       │   │
│               ▼               └───────────────────────┘   │
│  ┌──────────────────────────┐                             │
│  │ DatabaseHelper (JDBC)    │                             │
│  │ - INSERT / SELECT        │                             │
│  │ - Factory for Expense    │                             │
│  │   (OneTime/Recurring)    │                             │
│  └──────────────────────────┘                             │
└──────────────────────────────────────────────────────────┘

        MODEL LAYER (used by ALL layers above)
┌──────────────────────────────────────────────────────────┐
│  Expense (abstract base)   Budget        Category (enum)  │
│    ├─ OneTimeExpense                                      │
│    └─ RecurringExpense                                    │
└──────────────────────────────────────────────────────────┘
```

---

## Project Structure

```text
expense-tracker/
├── pom.xml                                        # Maven project configuration with JavaFX & SQLite
├── expenses.db                                    # Auto-generated SQLite database
├── src/
│   └── main/
│       └── java/
│           └── com/
│               └── tracker/
│                   ├── model/
│                   │   ├── Category.java          # Category Enum
│                   │   ├── Expense.java           # Abstract base class
│                   │   ├── OneTimeExpense.java    # Subclass for one-off expenses
│                   │   ├── RecurringExpense.java  # Subclass with frequency (Weekly/Monthly/Yearly)
│                   │   └── Budget.java            # Budget limits and percentage tracking
│                   │
│                   ├── exception/
│                   │   ├── InvalidAmountException.java # Thrown when amount <= 0
│                   │   └── DatabaseException.java      # Wraps SQL/JDBC exceptions
│                   │
│                   ├── dao/
│                   │   ├── ExpenseDAO.java        # DAO Interface (CRUD contracts)
│                   │   ├── DBConnection.java      # Singleton pattern for JDBC SQLite
│                   │   └── DatabaseHelper.java    # JDBC implementation & Expense Factory
│                   │
│                   ├── service/
│                   │   ├── ExpenseManager.java    # ArrayList (ordered list) + HashMap (category sums)
│                   │   ├── BudgetManager.java     # Percentage calculations and limits
│                   │   └── AlertThread.java       # Background Thread -> Platform.runLater()
│                   │
│                   ├── util/
│                   │   └── FileExporter.java      # FileOutputStream I/O to .txt report
│                   │
│                   └── ui/
│                       └── Main.java              # JavaFX Presentation Layer
```

---

## Architectural Highlights & Design Patterns

1. **Model Layer (Polymorphism & Abstraction)**
   * `Expense` is an abstract base class with common fields (`id`, `title`, `amount`, `category`, `date`) and abstract methods (`getExpenseType()`, `getDetails()`).
   * `OneTimeExpense` and `RecurringExpense` extend `Expense` to model distinct transaction types.
   * `Category` is a strongly typed enum with user-friendly display names.

2. **Data Access Layer (DAO, Singleton, Factory & Stream I/O)**
   * **Singleton Pattern**: `DBConnection` maintains a single synchronized connection and automatically provisions the SQLite database table.
   * **DAO Pattern**: `ExpenseDAO` decouples the database engine from the business logic.
   * **Factory Method**: `DatabaseHelper.createExpense(...)` reads the `expense_type` discriminator column and instantiates either a `OneTimeExpense` or `RecurringExpense`.
   * **Low-Level Stream I/O**: `FileExporter` utilizes `FileOutputStream` byte streams to output formatted `.txt` reports.

3. **Business Logic & Concurrency**
   * **In-Memory Caching & Indexing**: `ExpenseManager` maintains an `ArrayList<Expense>` for sequential ordering and a `HashMap<Category, Double>` for rapid aggregated category lookups.
   * **Custom Exception Handling**: Input errors trigger `InvalidAmountException`, and JDBC errors are wrapped in `DatabaseException`.
   * **Multithreading**: `AlertThread` runs as a daemon background worker. When budget consumption hits 80% or 100%, it safely updates the JavaFX UI using `Platform.runLater()`.

4. **Presentation Layer (JavaFX)**
   * **Dashboard**: Displays real-time spending metrics, a dynamic budget saturation `ProgressBar`, and an interactive `PieChart` by category.
   * **Add Expense**: Form inputs (`TextField`, `ComboBox`) with conditional fields for one-time vs recurring frequencies, wired via `EventHandler<ActionEvent>`.
   * **History View**: `TableView<Expense>` with live updates, formatted currency values, and delete actions.
   * **MenuBar**: `File` menu provides one-click `.txt` report export and application exit.

---

## How to Run

### Option 1: IntelliJ IDEA / Eclipse / VS Code
1. Open the folder `expense-tracker` in your IDE.
2. The IDE will automatically detect `pom.xml` and download the JavaFX and SQLite dependencies.
3. Run `com.tracker.ui.Main`.

### Option 2: Command Line (Maven)
In the project directory, execute:
```bash
mvn clean javafx:run
```
