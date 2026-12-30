@echo off
title BreakingNews.lk Desktop Launcher
set "URL=https://breakingnews.lk/"

:: Try Microsoft Edge in standalone app window mode
where msedge >nul 2>nul
if %errorlevel%==0 (
  start "" msedge --app="%URL%" --window-size=1200,820
  exit /b 0
)

if exist "%ProgramFiles(x86)%\Microsoft\Edge\Application\msedge.exe" (
  start "" "%ProgramFiles(x86)%\Microsoft\Edge\Application\msedge.exe" --app="%URL%" --window-size=1200,820
  exit /b 0
)

if exist "%ProgramFiles%\Microsoft\Edge\Application\msedge.exe" (
  start "" "%ProgramFiles%\Microsoft\Edge\Application\msedge.exe" --app="%URL%" --window-size=1200,820
  exit /b 0
)

:: Try Google Chrome in standalone app window mode
if exist "%ProgramFiles%\Google\Chrome\Application\chrome.exe" (
  start "" "%ProgramFiles%\Google\Chrome\Application\chrome.exe" --app="%URL%" --window-size=1200,820
  exit /b 0
)

if exist "%ProgramFiles(x86)%\Google\Chrome\Application\chrome.exe" (
  start "" "%ProgramFiles(x86)%\Google\Chrome\Application\chrome.exe" --app="%URL%" --window-size=1200,820
  exit /b 0
)

:: Fallback to default browser
start "" "%URL%"
