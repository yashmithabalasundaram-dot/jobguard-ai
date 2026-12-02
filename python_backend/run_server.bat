@echo off
title JobGuard AI - Python Server (Port 5000)
echo =========================================================
echo       JobGuard AI - Python Intelligence Server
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
echo [JobGuard AI] Starting server at http://localhost:5000
echo [JobGuard AI] Health Check: http://localhost:5000/health
echo.
echo Press Ctrl+C to stop the server at any time.
echo.

"%PY_EXE%" "%~dp0server.py"
pause
