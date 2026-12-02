@echo off
title JobGuard AI - Python Modules Demo
echo =========================================================
echo       JobGuard AI - Python Modules CLI Demo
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
echo.

"%PY_EXE%" "%~dp0main.py"
pause
