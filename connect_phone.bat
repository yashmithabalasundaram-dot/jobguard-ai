@echo off
title JobGuard AI - Connect Phone Setup
color 0A
echo =======================================================================
echo          JobGuard AI - Physical Phone Connection Bridge
echo =======================================================================
echo.
echo Connecting phone ports (80 & 8000) over ADB (USB or Wi-Fi)...
echo.
set ADB="%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe"

if not exist %ADB% (
    echo Error: adb.exe not found at %ADB%
    pause
    exit /b
)

%ADB% reverse tcp:80 tcp:80
%ADB% reverse tcp:8000 tcp:8000
echo.
echo Active Port Forwards on Phone:
%ADB% reverse --list
echo.
echo =======================================================================
echo  SUCCESS: Your physical phone can now communicate directly with your
echo  local PHP and Python AI backend servers over USB or Wi-Fi ADB!
echo.
echo  PC IP for direct Wi-Fi: 172.23.54.137
echo =======================================================================
echo.
pause
