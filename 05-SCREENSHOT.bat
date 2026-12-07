@echo off
setlocal
cd /d "%~dp0"
powershell.exe -NoProfile -File "scripts\device.ps1" -Action Screenshot
set "rc=%ERRORLEVEL%"
if not "%rc%"=="0" echo Failed with exit code %rc%. Review the message above.
pause
exit /b %rc%
