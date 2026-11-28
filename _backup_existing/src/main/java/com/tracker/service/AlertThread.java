package com.tracker.service;

import java.util.function.Consumer;

/**
 * Background monitoring thread that observes budget utilization.
 * Implements multithreading and thread-safe UI notification (Platform.runLater for JavaFX,
 * and direct consumer callback for Web/Headless environments).
 */
public class AlertThread extends Thread {
    private final BudgetManager budgetManager;
    private final Consumer<String> alertConsumer;
    private volatile boolean running = true;
    private boolean warningAlertSent = false;
    private boolean limitExceededAlertSent = false;
    private volatile String latestAlert = "System normal. Budget within healthy limit.";
    private volatile String alertSeverity = "normal"; // normal, warning, critical

    public AlertThread(BudgetManager budgetManager, Consumer<String> alertConsumer) {
        super("Budget-Alert-Thread");
        this.budgetManager = budgetManager;
        this.alertConsumer = alertConsumer;
        setDaemon(true); // Thread terminates automatically when server/app closes
    }

    public AlertThread(BudgetManager budgetManager) {
        this(budgetManager, null);
    }

    @Override
    public void run() {
        while (running) {
            try {
                checkBudgetThresholds();
                Thread.sleep(3000); // Check every 3 seconds
            } catch (InterruptedException e) {
                running = false;
                break;
            }
        }
    }

    /**
     * Checks if current spending has crossed the 80% or 100% threshold
     * and dispatches a notification.
     */
    public synchronized void checkBudgetThresholds() {
        double percentUsed = budgetManager.calculatePercentageUsed();

        if (percentUsed >= 100.0) {
            latestAlert = String.format("CRITICAL: You have exceeded 100%% of your budget! (%.1f%% spent)", percentUsed);
            alertSeverity = "critical";
            if (!limitExceededAlertSent) {
                limitExceededAlertSent = true;
                dispatchNotification(latestAlert);
            }
        } else if (percentUsed >= 80.0) {
            latestAlert = String.format("WARNING: You have consumed %.1f%% of your total budget limit.", percentUsed);
            alertSeverity = "warning";
            if (!warningAlertSent) {
                warningAlertSent = true;
                dispatchNotification(latestAlert);
            }
        } else {
            latestAlert = String.format("Healthy: Budget is on track (%.1f%% used).", percentUsed);
            alertSeverity = "normal";
            warningAlertSent = false;
            limitExceededAlertSent = false;
        }
    }

    /**
     * Safely dispatches the alert: uses Platform.runLater if JavaFX is present,
     * otherwise calls consumer directly.
     */
    private void dispatchNotification(String message) {
        try {
            Class<?> platformClass = Class.forName("javafx.application.Platform");
            java.lang.reflect.Method runLater = platformClass.getMethod("runLater", Runnable.class);
            runLater.invoke(null, (Runnable) () -> {
                if (alertConsumer != null) alertConsumer.accept(message);
            });
        } catch (Throwable t) {
            if (alertConsumer != null) {
                alertConsumer.accept(message);
            }
        }
    }

    public void triggerImmediateCheck() {
        checkBudgetThresholds();
    }

    public void stopMonitoring() {
        this.running = false;
        this.interrupt();
    }

    public String getLatestAlert() {
        return latestAlert;
    }

    public String getAlertSeverity() {
        return alertSeverity;
    }
}
