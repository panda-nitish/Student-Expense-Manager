package com.tracker.web;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import com.tracker.dao.ExpenseDAO;
import com.tracker.dao.LocalStoreHelper;
import com.tracker.exception.DatabaseException;
import com.tracker.exception.InvalidAmountException;
import com.tracker.model.*;
import com.tracker.service.AlertThread;
import com.tracker.service.BudgetManager;
import com.tracker.service.ExpenseManager;
import com.tracker.util.FileExporter;

import java.io.*;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.*;

/**
 * Built-in Web Server presentation layer utilizing standard JDK com.sun.net.httpserver.HttpServer.
 * Provides a modern, browser-accessible localhost UI without requiring JavaFX SDK or external IDEs.
 */
public class WebServer {
    private final int port;
    private final ExpenseDAO expenseDAO;
    private final ExpenseManager expenseManager;
    private final BudgetManager budgetManager;
    private final AlertThread alertThread;
    private HttpServer server;

    public WebServer(int port) {
        this.port = port;
        this.expenseDAO = new LocalStoreHelper();
        this.expenseManager = new ExpenseManager(expenseDAO);
        this.budgetManager = new BudgetManager(2000.0); // Default $2000 budget

        try {
            expenseManager.loadExpenses();
            budgetManager.updateSpent(expenseManager.getTotalSpent());
        } catch (DatabaseException e) {
            System.err.println("Database load error: " + e.getMessage());
        }

        // Multithreaded alert monitor
        this.alertThread = new AlertThread(budgetManager, alertMsg -> {
            System.out.println("[BACKGROUND ALERT]: " + alertMsg);
        });
        alertThread.start();
    }

    public void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress(port), 0);

        // Routing
        server.createContext("/", new UIHandler());
        server.createContext("/api/data", new DataApiHandler());
        server.createContext("/api/expenses", new ExpenseApiHandler());
        server.createContext("/api/budget", new BudgetApiHandler());
        server.createContext("/api/export", new ExportApiHandler());

        server.setExecutor(null); // Default single-thread or internal pool
        server.start();
        System.out.println("==================================================================");
        System.out.println("Expense Tracker Web Application started successfully!");
        System.out.println("Open your browser at: http://localhost:" + port);
        System.out.println("==================================================================");
    }

    public void stop() {
        if (alertThread != null) alertThread.stopMonitoring();
        if (server != null) server.stop(1);
    }

    /**
     * Serves the Single-Page Application (HTML + CSS + JavaScript + SVG Charts).
     */
    private class UIHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (!exchange.getRequestMethod().equalsIgnoreCase("GET")) {
                sendResponse(exchange, 405, "Method Not Allowed");
                return;
            }

            String html = getDashboardHTML();
            byte[] bytes = html.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
            exchange.sendResponseHeaders(200, bytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        }
    }

    /**
     * API Handler returning real-time metrics, budget, categories, and expense list.
     */
    private class DataApiHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (!exchange.getRequestMethod().equalsIgnoreCase("GET")) {
                sendResponse(exchange, 405, "Method Not Allowed");
                return;
            }

            double totalSpent = expenseManager.getTotalSpent();
            budgetManager.updateSpent(totalSpent);
            alertThread.checkBudgetThresholds();

            StringBuilder json = new StringBuilder();
            json.append("{");

            // Budget
            Budget b = budgetManager.getBudget();
            json.append("\"budget\":{")
                .append("\"totalLimit\":").append(b.getTotalLimit()).append(",")
                .append("\"currentSpent\":").append(b.getCurrentSpent()).append(",")
                .append("\"percentageUsed\":").append(String.format(Locale.US, "%.2f", b.getPercentageUsed())).append(",")
                .append("\"remaining\":").append(String.format(Locale.US, "%.2f", b.getRemainingBudget())).append(",")
                .append("\"isExceeded\":").append(b.isExceeded())
                .append("},");

            // Alert status from AlertThread
            json.append("\"alert\":{")
                .append("\"message\":\"").append(escapeJson(alertThread.getLatestAlert())).append("\",")
                .append("\"severity\":\"").append(alertThread.getAlertSeverity()).append("\"")
                .append("},");

            // Category Totals
            json.append("\"categoryTotals\":{");
            Map<Category, Double> catMap = expenseManager.getCategoryTotalsMap();
            boolean first = true;
            for (Category c : Category.values()) {
                if (!first) json.append(",");
                json.append("\"").append(c.name()).append("\":").append(catMap.getOrDefault(c, 0.0));
                first = false;
            }
            json.append("},");

            // Expenses
            json.append("\"expenses\":[");
            List<Expense> list = expenseManager.getExpenseList();
            for (int i = 0; i < list.size(); i++) {
                Expense exp = list.get(i);
                if (i > 0) json.append(",");
                json.append("{")
                    .append("\"id\":").append(exp.getId()).append(",")
                    .append("\"title\":\"").append(escapeJson(exp.getTitle())).append("\",")
                    .append("\"amount\":").append(exp.getAmount()).append(",")
                    .append("\"category\":\"").append(exp.getCategory().name()).append("\",")
                    .append("\"categoryDisplay\":\"").append(escapeJson(exp.getCategory().getDisplayName())).append("\",")
                    .append("\"date\":\"").append(exp.getDate()).append("\",")
                    .append("\"type\":\"").append(escapeJson(exp.getExpenseType())).append("\",")
                    .append("\"details\":\"").append(escapeJson(exp.getDetails())).append("\"")
                    .append("}");
            }
            json.append("]}");

            sendJsonResponse(exchange, 200, json.toString());
        }
    }

    /**
     * API Handler for adding and deleting expenses.
     */
    private class ExpenseApiHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String method = exchange.getRequestMethod();

            if ("POST".equalsIgnoreCase(method)) {
                String body = readBody(exchange);
                Map<String, String> params = parseForm(body);

                String action = params.getOrDefault("action", "add");

                if ("delete".equalsIgnoreCase(action)) {
                    try {
                        int id = Integer.parseInt(params.get("id"));
                        Expense toDelete = null;
                        for (Expense e : expenseManager.getExpenseList()) {
                            if (e.getId() == id) {
                                toDelete = e;
                                break;
                            }
                        }
                        if (toDelete != null) {
                            expenseManager.deleteExpense(toDelete);
                            budgetManager.updateSpent(expenseManager.getTotalSpent());
                            alertThread.triggerImmediateCheck();
                            sendJsonResponse(exchange, 200, "{\"success\":true}");
                        } else {
                            sendJsonResponse(exchange, 404, "{\"error\":\"Expense not found\"}");
                        }
                    } catch (Exception e) {
                        sendJsonResponse(exchange, 500, "{\"error\":\"" + escapeJson(e.getMessage()) + "\"}");
                    }
                    return;
                }

                // Add Expense
                try {
                    String title = params.getOrDefault("title", "").trim();
                    String amountStr = params.getOrDefault("amount", "0").trim();
                    String categoryStr = params.getOrDefault("category", "FOOD");
                    String typeStr = params.getOrDefault("type", "One-Time");
                    String frequency = params.getOrDefault("frequency", "Monthly");
                    String note = params.getOrDefault("note", "");
                    String dateStr = params.getOrDefault("date", LocalDate.now().toString());

                    if (title.isEmpty()) {
                        sendJsonResponse(exchange, 400, "{\"error\":\"Title cannot be empty\"}");
                        return;
                    }

                    double amount = Double.parseDouble(amountStr);
                    Category category = Category.valueOf(categoryStr);
                    LocalDate date = LocalDate.parse(dateStr);

                    Expense expense;
                    if ("Recurring".equalsIgnoreCase(typeStr)) {
                        expense = new RecurringExpense(title, amount, category, date, frequency);
                    } else {
                        expense = new OneTimeExpense(title, amount, category, date, note);
                    }

                    // Delegate to ExpenseManager (Business Logic + InvalidAmountException validation)
                    expenseManager.addExpense(expense);
                    budgetManager.updateSpent(expenseManager.getTotalSpent());
                    alertThread.triggerImmediateCheck();

                    sendJsonResponse(exchange, 200, "{\"success\":true}");

                } catch (NumberFormatException e) {
                    sendJsonResponse(exchange, 400, "{\"error\":\"Amount must be a valid number.\"}");
                } catch (InvalidAmountException e) {
                    sendJsonResponse(exchange, 400, "{\"error\":\"" + escapeJson(e.getMessage()) + "\"}");
                } catch (DatabaseException e) {
                    sendJsonResponse(exchange, 500, "{\"error\":\"Database error: " + escapeJson(e.getMessage()) + "\"}");
                } catch (Exception e) {
                    sendJsonResponse(exchange, 400, "{\"error\":\"Invalid input: " + escapeJson(e.getMessage()) + "\"}");
                }

            } else {
                sendResponse(exchange, 405, "Method Not Allowed");
            }
        }
    }

    /**
     * API Handler for updating Budget limit.
     */
    private class BudgetApiHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                String body = readBody(exchange);
                Map<String, String> params = parseForm(body);
                try {
                    double limit = Double.parseDouble(params.get("limit"));
                    budgetManager.updateLimit(limit);
                    alertThread.triggerImmediateCheck();
                    sendJsonResponse(exchange, 200, "{\"success\":true}");
                } catch (Exception e) {
                    sendJsonResponse(exchange, 400, "{\"error\":\"" + escapeJson(e.getMessage()) + "\"}");
                }
            } else {
                sendResponse(exchange, 405, "Method Not Allowed");
            }
        }
    }

    /**
     * API Handler for exporting reports using FileExporter (FileOutputStream).
     */
    private class ExportApiHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            File exportFile = new File("expenses_report.txt");
            FileExporter.exportToTextFile(expenseManager.getExpenseList(), budgetManager.getBudget(), exportFile);

            exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=UTF-8");
            exchange.getResponseHeaders().set("Content-Disposition", "attachment; filename=\"expenses_report.txt\"");

            byte[] bytes = new byte[(int) exportFile.length()];
            try (FileInputStream fis = new FileInputStream(exportFile)) {
                fis.read(bytes);
            }

            exchange.sendResponseHeaders(200, bytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        }
    }

    private static String readBody(HttpExchange exchange) throws IOException {
        try (InputStream is = exchange.getRequestBody();
             ByteArrayOutputStream bos = new ByteArrayOutputStream()) {
            byte[] buf = new byte[1024];
            int read;
            while ((read = is.read(buf)) != -1) {
                bos.write(buf, 0, read);
            }
            return bos.toString(StandardCharsets.UTF_8);
        }
    }

    private static Map<String, String> parseForm(String formData) {
        Map<String, String> map = new HashMap<>();
        if (formData == null || formData.isBlank()) return map;

        String[] pairs = formData.split("&");
        for (String pair : pairs) {
            int idx = pair.indexOf("=");
            if (idx > 0) {
                String key = URLDecoder.decode(pair.substring(0, idx), StandardCharsets.UTF_8);
                String val = URLDecoder.decode(pair.substring(idx + 1), StandardCharsets.UTF_8);
                map.put(key, val);
            }
        }
        return map;
    }

    private static void sendJsonResponse(HttpExchange exchange, int status, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static void sendResponse(HttpExchange exchange, int status, String message) throws IOException {
        byte[] bytes = message.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static String escapeJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "");
    }

    /**
     * Modern, responsive HTML5 + CSS + JavaScript single-page application.
     */
    private String getDashboardHTML() {
        return """
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Personal Expense & Budget Tracker</title>
    <style>
        :root {
            --primary: #2563eb;
            --primary-hover: #1d4ed8;
            --bg: #f8fafc;
            --card-bg: #ffffff;
            --text-main: #0f172a;
            --text-muted: #64748b;
            --border: #e2e8f0;
            --danger: #ef4444;
            --warning: #f59e0b;
            --success: #10b981;
        }
        * { box-sizing: border-box; margin: 0; padding: 0; font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, Helvetica, Arial, sans-serif; }
        body { background: var(--bg); color: var(--text-main); min-height: 100vh; padding-bottom: 40px; }
        
        /* Top Navigation Bar */
        .navbar { background: #1e293b; color: white; padding: 14px 28px; display: flex; justify-content: space-between; align-items: center; box-shadow: 0 2px 4px rgba(0,0,0,0.1); }
        .navbar h1 { font-size: 20px; font-weight: 700; display: flex; align-items: center; gap: 10px; }
        .nav-actions { display: flex; gap: 12px; }
        .btn-outline { background: transparent; border: 1px solid #475569; color: #f1f5f9; padding: 7px 14px; border-radius: 6px; cursor: pointer; font-size: 13px; font-weight: 500; transition: all 0.2s; }
        .btn-outline:hover { background: #334155; border-color: #94a3b8; }
        
        /* Alert Banner */
        .alert-banner { padding: 12px 24px; font-weight: 600; font-size: 14px; display: flex; align-items: center; justify-content: space-between; transition: all 0.3s; }
        .alert-normal { background: #ecfdf5; color: #065f46; border-bottom: 2px solid #a7f3d0; }
        .alert-warning { background: #fffbeb; color: #92400e; border-bottom: 2px solid #fde68a; }
        .alert-critical { background: #fef2f2; color: #991b1b; border-bottom: 2px solid #fecaca; }

        /* Container */
        .container { max-width: 1200px; margin: 24px auto; padding: 0 20px; }

        /* Metrics Row */
        .metrics-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(220px, 1fr)); gap: 16px; margin-bottom: 24px; }
        .metric-card { background: var(--card-bg); padding: 20px; border-radius: 10px; border: 1px solid var(--border); box-shadow: 0 1px 3px rgba(0,0,0,0.05); }
        .metric-title { font-size: 13px; font-weight: 600; color: var(--text-muted); text-transform: uppercase; letter-spacing: 0.5px; }
        .metric-value { font-size: 26px; font-weight: 700; margin-top: 8px; color: var(--text-main); }
        .progress-bar-container { width: 100%; background: #e2e8f0; height: 10px; border-radius: 5px; margin-top: 14px; overflow: hidden; }
        .progress-bar { height: 100%; border-radius: 5px; transition: width 0.4s ease; }

        /* Content Layout */
        .main-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 24px; margin-bottom: 24px; }
        @media(max-width: 860px) { .main-grid { grid-template-columns: 1fr; } }
        
        .card { background: var(--card-bg); border: 1px solid var(--border); border-radius: 10px; padding: 22px; box-shadow: 0 1px 3px rgba(0,0,0,0.05); }
        .card h2 { font-size: 17px; font-weight: 700; margin-bottom: 18px; color: #1e293b; border-bottom: 1px solid #f1f5f9; padding-bottom: 10px; }

        /* Form Controls */
        .form-group { margin-bottom: 14px; }
        .form-group label { display: block; font-size: 13px; font-weight: 600; color: #475569; margin-bottom: 5px; }
        .form-control { width: 100%; padding: 9px 12px; font-size: 14px; border: 1px solid var(--border); border-radius: 6px; outline: none; transition: border-color 0.2s; }
        .form-control:focus { border-color: var(--primary); }
        .form-row { display: grid; grid-template-columns: 1fr 1fr; gap: 12px; }
        .btn-submit { background: var(--primary); color: white; border: none; padding: 11px 18px; border-radius: 6px; font-size: 14px; font-weight: 600; cursor: pointer; width: 100%; margin-top: 10px; transition: background 0.2s; }
        .btn-submit:hover { background: var(--primary-hover); }

        /* Pie Chart Container */
        .chart-box { display: flex; flex-direction: column; align-items: center; justify-content: center; min-height: 280px; }
        .chart-legend { margin-top: 15px; display: flex; flex-wrap: wrap; gap: 10px; justify-content: center; }
        .legend-item { display: flex; align-items: center; font-size: 12px; font-weight: 500; }
        .legend-dot { width: 12px; height: 12px; border-radius: 3px; margin-right: 6px; }

        /* Table */
        .table-responsive { width: 100%; overflow-x: auto; }
        table { width: 100%; border-collapse: collapse; text-align: left; font-size: 13px; }
        th { background: #f8fafc; padding: 12px; font-weight: 600; color: var(--text-muted); border-bottom: 1px solid var(--border); }
        td { padding: 12px; border-bottom: 1px solid var(--border); vertical-align: middle; }
        tr:hover { background: #f8fafc; }
        .badge { display: inline-block; padding: 3px 8px; border-radius: 4px; font-size: 11px; font-weight: 600; background: #e2e8f0; color: #475569; }
        .badge-recurring { background: #e0e7ff; color: #3730a3; }
        .btn-delete { background: #fee2e2; color: #b91c1c; border: 1px solid #fca5a5; padding: 4px 10px; border-radius: 4px; cursor: pointer; font-size: 12px; font-weight: 600; }
        .btn-delete:hover { background: #fecaca; }
    </style>
</head>
<body>

    <!-- Header Navigation -->
    <div class="navbar">
        <h1>📊 Personal Expense & Budget Tracker</h1>
        <div class="nav-actions">
            <button class="btn-outline" onclick="changeBudget()">⚙️ Set Budget Limit</button>
            <a href="/api/export" class="btn-outline" style="text-decoration:none;">📥 Export Report (.txt)</a>
        </div>
    </div>

    <!-- Alert Banner -->
    <div id="alertBanner" class="alert-banner alert-normal">
        <span id="alertMessage">Loading system status...</span>
        <span style="font-size:12px; font-weight:normal;">Live Multithreaded Monitor</span>
    </div>

    <div class="container">

        <!-- KPI Metrics -->
        <div class="metrics-grid">
            <div class="metric-card">
                <div class="metric-title">Total Spent</div>
                <div class="metric-value" id="valTotalSpent">$0.00</div>
            </div>
            <div class="metric-card">
                <div class="metric-title">Budget Limit</div>
                <div class="metric-value" id="valBudgetLimit">$0.00</div>
            </div>
            <div class="metric-card">
                <div class="metric-title">Budget Used</div>
                <div class="metric-value" id="valPercentage">0.0%</div>
                <div class="progress-bar-container">
                    <div id="progressBar" class="progress-bar" style="width: 0%; background: var(--success);"></div>
                </div>
            </div>
            <div class="metric-card">
                <div class="metric-title">Remaining Balance</div>
                <div class="metric-value" id="valRemaining" style="color: var(--success);">$0.00</div>
            </div>
        </div>

        <!-- Main Workspace (Add Expense + Pie Chart) -->
        <div class="main-grid">
            <!-- Add Expense Card -->
            <div class="card">
                <h2>➕ Record New Expense</h2>
                <form id="expenseForm" onsubmit="submitExpense(event)">
                    <div class="form-group">
                        <label>Expense Title</label>
                        <input type="text" id="title" class="form-control" placeholder="e.g. Groceries, Netflix, Gas" required>
                    </div>

                    <div class="form-row">
                        <div class="form-group">
                            <label>Amount ($)</label>
                            <input type="number" step="0.01" id="amount" class="form-control" placeholder="e.g. 45.50" required>
                        </div>
                        <div class="form-group">
                            <label>Category</label>
                            <select id="category" class="form-control">
                                <option value="FOOD">Food & Dining</option>
                                <option value="TRANSPORTATION">Transportation</option>
                                <option value="HOUSING">Housing & Rent</option>
                                <option value="UTILITIES">Utilities & Bills</option>
                                <option value="ENTERTAINMENT">Entertainment</option>
                                <option value="HEALTHCARE">Healthcare</option>
                                <option value="SHOPPING">Shopping</option>
                                <option value="OTHER">Other</option>
                            </select>
                        </div>
                    </div>

                    <div class="form-row">
                        <div class="form-group">
                            <label>Expense Type</label>
                            <select id="type" class="form-control" onchange="toggleTypeFields()">
                                <option value="One-Time">One-Time Expense</option>
                                <option value="Recurring">Recurring Expense</option>
                            </select>
                        </div>
                        <div class="form-group" id="cycleGroup" style="display:none;">
                            <label>Billing Cycle</label>
                            <select id="frequency" class="form-control">
                                <option value="Weekly">Weekly</option>
                                <option value="Monthly" selected>Monthly</option>
                                <option value="Yearly">Yearly</option>
                            </select>
                        </div>
                        <div class="form-group" id="noteGroup">
                            <label>Note</label>
                            <input type="text" id="note" class="form-control" placeholder="Optional notes">
                        </div>
                    </div>

                    <div class="form-group">
                        <label>Date</label>
                        <input type="date" id="date" class="form-control" required>
                    </div>

                    <button type="submit" class="btn-submit">Add Expense</button>
                </form>
            </div>

            <!-- Spending by Category (Pie Chart) -->
            <div class="card">
                <h2>📈 Spending by Category</h2>
                <div class="chart-box">
                    <svg id="pieSvg" width="220" height="220" viewBox="-1.1 -1.1 2.2 2.2" style="transform: rotate(-90deg);"></svg>
                    <div id="chartLegend" class="chart-legend"></div>
                </div>
            </div>
        </div>

        <!-- Expense History Table -->
        <div class="card">
            <h2>📜 Expense History Log</h2>
            <div class="table-responsive">
                <table>
                    <thead>
                        <tr>
                            <th>ID</th>
                            <th>Title</th>
                            <th>Amount</th>
                            <th>Category</th>
                            <th>Type</th>
                            <th>Details</th>
                            <th>Date</th>
                            <th>Action</th>
                        </tr>
                    </thead>
                    <tbody id="historyTableBody">
                        <tr><td colspan="8" style="text-align:center; color:#94a3b8;">Loading transactions...</td></tr>
                    </tbody>
                </table>
            </div>
        </div>
    </div>

    <script>
        const CATEGORY_COLORS = {
            'FOOD': '#ef4444',
            'TRANSPORTATION': '#f97316',
            'HOUSING': '#f59e0b',
            'UTILITIES': '#10b981',
            'ENTERTAINMENT': '#8b5cf6',
            'HEALTHCARE': '#06b6d4',
            'SHOPPING': '#ec4899',
            'OTHER': '#64748b'
        };

        document.getElementById('date').value = new Date().toISOString().split('T')[0];

        function toggleTypeFields() {
            const isRecurring = document.getElementById('type').value === 'Recurring';
            document.getElementById('cycleGroup').style.display = isRecurring ? 'block' : 'none';
            document.getElementById('noteGroup').style.display = isRecurring ? 'none' : 'block';
        }

        async function fetchData() {
            try {
                const res = await fetch('/api/data');
                const data = await res.json();
                renderUI(data);
            } catch (err) {
                console.error('Failed to load data:', err);
            }
        }

        function renderUI(data) {
            // Update Metrics
            document.getElementById('valTotalSpent').innerText = '$' + data.budget.currentSpent.toFixed(2);
            document.getElementById('valBudgetLimit').innerText = '$' + data.budget.totalLimit.toFixed(2);
            document.getElementById('valPercentage').innerText = data.budget.percentageUsed + '%';
            document.getElementById('valRemaining').innerText = '$' + data.budget.remaining;

            const pct = Math.min(100, parseFloat(data.budget.percentageUsed));
            const pBar = document.getElementById('progressBar');
            pBar.style.width = pct + '%';

            if (parseFloat(data.budget.percentageUsed) >= 100) {
                pBar.style.background = 'var(--danger)';
                document.getElementById('valRemaining').style.color = 'var(--danger)';
            } else if (parseFloat(data.budget.percentageUsed) >= 80) {
                pBar.style.background = 'var(--warning)';
                document.getElementById('valRemaining').style.color = 'var(--warning)';
            } else {
                pBar.style.background = 'var(--success)';
                document.getElementById('valRemaining').style.color = 'var(--success)';
            }

            // Update Alert Banner
            const banner = document.getElementById('alertBanner');
            const alertMsg = document.getElementById('alertMessage');
            alertMsg.innerText = data.alert.message;
            banner.className = 'alert-banner alert-' + data.alert.severity;

            // Render SVG Pie Chart
            renderPieChart(data.categoryTotals);

            // Render Table
            renderTable(data.expenses);
        }

        function renderPieChart(catTotals) {
            const svg = document.getElementById('pieSvg');
            const legend = document.getElementById('chartLegend');
            svg.innerHTML = '';
            legend.innerHTML = '';

            let total = 0;
            for (let cat in catTotals) total += catTotals[cat];

            if (total === 0) {
                svg.innerHTML = '<circle cx="0" cy="0" r="0.9" fill="#f1f5f9" stroke="#cbd5e1" stroke-width="0.05"/>';
                legend.innerHTML = '<span style="color:#94a3b8; font-size:13px;">No expense data recorded yet.</span>';
                return;
            }

            let accumulatedAngle = 0;
            for (let cat in catTotals) {
                const val = catTotals[cat];
                if (val <= 0) continue;

                const sliceAngle = (val / total) * 2 * Math.PI;
                const x1 = Math.cos(accumulatedAngle);
                const y1 = Math.sin(accumulatedAngle);
                accumulatedAngle += sliceAngle;
                const x2 = Math.cos(accumulatedAngle);
                const y2 = Math.sin(accumulatedAngle);
                const largeArc = sliceAngle > Math.PI ? 1 : 0;

                const color = CATEGORY_COLORS[cat] || '#64748b';

                let path;
                if (sliceAngle >= 2 * Math.PI - 0.001) {
                    path = document.createElementNS('http://www.w3.org/2000/svg', 'circle');
                    path.setAttribute('cx', '0');
                    path.setAttribute('cy', '0');
                    path.setAttribute('r', '1');
                    path.setAttribute('fill', color);
                } else {
                    path = document.createElementNS('http://www.w3.org/2000/svg', 'path');
                    const d = `M 0 0 L ${x1} ${y1} A 1 1 0 ${largeArc} 1 ${x2} ${y2} Z`;
                    path.setAttribute('d', d);
                    path.setAttribute('fill', color);
                }
                svg.appendChild(path);

                // Legend entry
                const item = document.createElement('div');
                item.className = 'legend-item';
                item.innerHTML = `<span class="legend-dot" style="background:${color};"></span>${cat}: $${val.toFixed(2)}`;
                legend.appendChild(item);
            }
        }

        function renderTable(expenses) {
            const tbody = document.getElementById('historyTableBody');
            tbody.innerHTML = '';

            if (expenses.length === 0) {
                tbody.innerHTML = '<tr><td colspan="8" style="text-align:center; color:#94a3b8; padding:24px;">No expenses logged yet. Add your first expense above!</td></tr>';
                return;
            }

            expenses.forEach(exp => {
                const tr = document.createElement('tr');
                const isRecurring = exp.type.includes('Recurring');
                const badgeClass = isRecurring ? 'badge badge-recurring' : 'badge';

                tr.innerHTML = `
                    <td><strong>#${exp.id}</strong></td>
                    <td><strong>${escapeHtml(exp.title)}</strong></td>
                    <td style="font-weight:700; color:#1e293b;">$${exp.amount.toFixed(2)}</td>
                    <td><span class="badge" style="background:#f1f5f9;">${escapeHtml(exp.categoryDisplay)}</span></td>
                    <td><span class="${badgeClass}">${escapeHtml(exp.type)}</span></td>
                    <td style="color:#64748b;">${escapeHtml(exp.details)}</td>
                    <td>${exp.date}</td>
                    <td><button class="btn-delete" onclick="deleteExpense(${exp.id})">Delete</button></td>
                `;
                tbody.appendChild(tr);
            });
        }

        async function submitExpense(e) {
            e.preventDefault();
            const title = document.getElementById('title').value;
            const amount = document.getElementById('amount').value;
            const category = document.getElementById('category').value;
            const type = document.getElementById('type').value;
            const frequency = document.getElementById('frequency').value;
            const note = document.getElementById('note').value;
            const date = document.getElementById('date').value;

            const params = new URLSearchParams();
            params.append('action', 'add');
            params.append('title', title);
            params.append('amount', amount);
            params.append('category', category);
            params.append('type', type);
            params.append('frequency', frequency);
            params.append('note', note);
            params.append('date', date);

            try {
                const res = await fetch('/api/expenses', {
                    method: 'POST',
                    headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
                    body: params.toString()
                });
                const result = await res.json();
                if (result.success) {
                    document.getElementById('title').value = '';
                    document.getElementById('amount').value = '';
                    document.getElementById('note').value = '';
                    fetchData();
                } else {
                    alert('Error: ' + result.error);
                }
            } catch (err) {
                alert('Failed to save expense: ' + err.message);
            }
        }

        async function deleteExpense(id) {
            if (!confirm('Are you sure you want to delete expense #' + id + '?')) return;
            const params = new URLSearchParams();
            params.append('action', 'delete');
            params.append('id', id);

            try {
                const res = await fetch('/api/expenses', {
                    method: 'POST',
                    headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
                    body: params.toString()
                });
                const result = await res.json();
                if (result.success) {
                    fetchData();
                } else {
                    alert('Error: ' + result.error);
                }
            } catch (err) {
                alert('Failed to delete expense: ' + err.message);
            }
        }

        async function changeBudget() {
            const current = document.getElementById('valBudgetLimit').innerText.replace('$', '');
            const newLimit = prompt('Enter new Monthly Budget Limit ($):', current);
            if (!newLimit) return;

            const params = new URLSearchParams();
            params.append('limit', newLimit.trim());

            try {
                const res = await fetch('/api/budget', {
                    method: 'POST',
                    headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
                    body: params.toString()
                });
                const result = await res.json();
                if (result.success) {
                    fetchData();
                } else {
                    alert('Error: ' + result.error);
                }
            } catch (err) {
                alert('Failed to update budget: ' + err.message);
            }
        }

        function escapeHtml(str) {
            if (!str) return '';
            return str.replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;");
        }

        // Initial fetch and 3-second polling
        fetchData();
        setInterval(fetchData, 3000);
    </script>
</body>
</html>
""";
    }

    public static void main(String[] args) {
        int port = 8080;
        if (args.length > 0) {
            try {
                port = Integer.parseInt(args[0]);
            } catch (NumberFormatException ignored) {}
        }

        try {
            WebServer app = new WebServer(port);
            app.start();
        } catch (IOException e) {
            System.err.println("Failed to start WebServer on port " + port + ": " + e.getMessage());
            System.exit(1);
        }
    }
}
