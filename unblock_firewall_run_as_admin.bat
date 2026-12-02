@echo off
title JobGuard AI - Unblock Apache Windows Firewall
echo =======================================================================
echo     JobGuard AI - Unblock Apache HTTP Server in Windows Firewall
echo =======================================================================
echo.
echo Requesting administrator privileges to allow Apache through firewall...
powershell -NoProfile -ExecutionPolicy Bypass -Command "Start-Process cmd -ArgumentList '/c netsh advfirewall firewall set rule name=\"Apache HTTP Server\" new action=allow & pause' -Verb RunAs"
echo If UAC prompt appeared, click Yes to allow Apache.
pause
