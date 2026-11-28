@echo off
title Personal Expense & Budget Tracker
cd /d "%~dp0"
echo ================================================================
echo        Personal Expense & Budget Tracker (Web Application)
echo ================================================================
echo Starting backend server on http://localhost:8080 ...
echo Opening your browser...
start "" http://localhost:8080
"C:\Program Files\Java\jdk-26.0.2.1\bin\java.exe" -cp "target\classes" com.tracker.web.WebServer 8080
pause
