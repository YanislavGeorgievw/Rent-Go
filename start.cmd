@echo off
rem Double-click to start Rent-Go with demo data. The demo data loads only into an empty database.
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0scripts\start.ps1" -Demo
pause
