@echo off
title Student Expense Tracker
cd /d "%~dp0"

if exist "dist\student-expense-tracker-1.0.0.jar" (
  echo Starting Student Expense Tracker...
  java -jar "dist\student-expense-tracker-1.0.0.jar"
  goto :eof
)

if exist "target\student-expense-tracker-1.0.0.jar" (
  echo Starting Student Expense Tracker...
  java -jar "target\student-expense-tracker-1.0.0.jar"
  goto :eof
)

echo Runnable jar not found.
echo Build it first with: mvn clean package
echo Then run: java -jar target\student-expense-tracker-1.0.0.jar
pause
