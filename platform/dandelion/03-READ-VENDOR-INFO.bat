@echo off
setlocal
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp003-READ-VENDOR-INFO.ps1"
exit /b %ERRORLEVEL%
