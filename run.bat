@echo off
chcp 65001 >nul
cd /d "%~dp0"

echo Building and installing Android_Pomodoro ...
echo.

powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0run.ps1"

if errorlevel 1 (
    echo.
    echo [FAILED] Check the messages above.
)

echo.
pause
