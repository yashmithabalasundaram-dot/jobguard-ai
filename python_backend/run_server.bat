@echo off
set "PYTHONHOME=C:\Program Files\MySQL\MySQL Workbench 8.0\python"
echo Starting JobGuard AI Python Server...
"C:\Program Files\MySQL\MySQL Workbench 8.0\python.exe" "%~dp0server.py"
pause
