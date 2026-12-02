@echo off
title JobGuard AI - Python FastAPI AI Service (Port 8000)
echo =========================================================
echo    JobGuard AI - Python FastAPI Intelligence Service
echo =========================================================
echo.

cd /d "%~dp0"
set "VENV_PY=%~dp0venv\Scripts\python.exe"

if not exist "%VENV_PY%" (
    echo [ERROR] Virtual environment python.exe not found at %VENV_PY%!
    pause
    exit /b 1
)

echo [JobGuard AI] Using Virtual Environment: %VENV_PY%
echo [JobGuard AI] Starting FastAPI on http://127.0.0.1:8000
echo [JobGuard AI] Swagger UI Docs:  http://127.0.0.1:8000/docs
echo [JobGuard AI] Health Check:     http://127.0.0.1:8000/health
echo.
echo Press Ctrl+C to stop the server at any time.
echo.

"%VENV_PY%" -m uvicorn app.main:app --reload --host 127.0.0.1 --port 8000
pause
