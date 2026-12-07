@echo off
setlocal
cd /d "%~dp0"
powershell.exe -NoProfile -File "scripts\build-apk.ps1" 
set "rc=%ERRORLEVEL%"
if not "%rc%"=="0" echo Failed with exit code %rc%. Review the message above.
pause
exit /b %rc%
