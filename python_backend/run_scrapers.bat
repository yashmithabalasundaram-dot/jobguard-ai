@echo off
title JobGuard AI - Live Job Scraper Service
echo =========================================================
echo       JobGuard AI - Real-Time Job Scraper
echo =========================================================
echo.

set "PY_EXE=%LOCALAPPDATA%\Programs\Python\Python312\python.exe"

if not exist "%PY_EXE%" (
    where py >nul 2>nul
    if %ERRORLEVEL% equ 0 (
        set "PY_EXE=py -3.12"
    ) else (
        where python >nul 2>nul
        if %ERRORLEVEL% equ 0 (
            set "PY_EXE=python"
        )
    )
)

echo [JobGuard AI] Using Python: %PY_EXE%
echo [JobGuard AI] Running all scrapers and syncing to MySQL...
echo.

"%PY_EXE%" "%~dp0scraper_service.py" --run-once
pause
