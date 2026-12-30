@echo off
title Build BreakingNews.lk Windows EXE
cd /d "%~dp0"

echo ==============================================
echo   BreakingNews.lk - Windows EXE Builder
echo ==============================================
echo.

where node >nul 2>nul
if %errorlevel% neq 0 (
  echo [!] Node.js is not installed yet.
  echo Please install Node.js LTS from https://nodejs.org/
  echo Then double-click this file again!
  pause
  start "" "https://nodejs.org/"
  exit /b 1
)

echo [1/2] Installing desktop app tools (first time only)...
call npm install
if %errorlevel% neq 0 (
  echo [!] Failed to install packages. Check your internet connection.
  pause
  exit /b 1
)

echo.
echo [2/2] Building BreakingNews.lk Windows EXE files...
call npm run dist:win
if %errorlevel% neq 0 (
  echo [!] Build failed.
  pause
  exit /b 1
)

echo.
echo [DONE!] Your .exe files are inside the "dist" folder!
start "" "%~dp0dist"
pause
