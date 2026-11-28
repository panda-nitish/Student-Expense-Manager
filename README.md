# Student Expense Tracker (Java Swing)

A simple desktop **Student Expense Tracker** built with **Java 17**, **Swing**, **Maven**, and **SQLite** (via `sqlite-jdbc`).  
It lets you add/edit/delete income and expenses, filter by month, view summaries, export shown transactions to CSV, and toggle light/dark mode.

## ▶ Run the app (local)

> **Important:** A Swing desktop app **cannot run directly inside the GitHub website/browser**. You need to download it (or clone the repo) and run it on your computer with **Java 17+** installed.

### Option 1 — Download and run the JAR (easiest)
1. Download `dist/student-expense-tracker-1.0.0.jar` from this repository.
2. Open a terminal in the folder where you downloaded it and run:
   ```bash
   java -jar student-expense-tracker-1.0.0.jar
   ```
   - Requires: **Java 17 or newer** (`java -version`)

### Option 2 — Clone the repo and double-click/run script (Windows)
1. Clone or download this repository.
2. Double-click **`run-app.bat`** (or run it from terminal).  
   It starts `dist/student-expense-tracker-1.0.0.jar` if present.

### Option 3 — Build from source
```bash
mvn clean package
java -jar target/student-expense-tracker-1.0.0.jar
```
(Or on Windows you can run the JAR with `java -jar target\student-expense-tracker-1.0.0.jar`.)

RUN IN COMMAND PROMPT:
cd C:\Users\USER\.gemini\antigravity\scratch\expense-tracker   (DESIRED FILE LOCATION)

java -jar dist\student-expense-tracker-1.0.0.jar

## Data storage
- Database: SQLite file created automatically at  
  `<your home folder>/.student-expense-tracker/expenses.db`
- No database server, username, or password required.

## Features
- Add, edit, delete transactions (double-click a row to edit)
- Month filter (“All Time” + months with data), defaults to current month
- Summary cards: Balance, Total Income, Total Expenses
- Table: Date, Description, Category, Type, Amount (income green, expenses red)
- CSV export of currently shown transactions
- Light/dark theme toggle (remembered)
- Input validation with friendly error messages

## Project notes
- GUI: Java Swing
- Build: Maven
- Dependency: `org.xerial:sqlite-jdbc` only
- Main class: `com.expensetracker.Main`
- `_backup_existing/` contains files from a previous project version that were in this workspace (kept for reference).
