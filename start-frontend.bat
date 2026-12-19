@echo off
REM Starts the React frontend (Vite) at http://localhost:5173
REM Requires Node.js 18+  (https://nodejs.org)
setlocal
cd /d "%~dp0frontend"

where node >nul 2>nul
if errorlevel 1 (
  echo Node.js was not found on PATH.
  echo Install the LTS version from https://nodejs.org and reopen this window.
  pause
  exit /b 1
)

if not exist "node_modules\vite" (
  echo Installing frontend dependencies ^(first run may take a minute^)...
  call npm install
  if errorlevel 1 (
    echo.
    echo npm install failed. If this keeps happening, delete node_modules:
    echo     rmdir /s /q node_modules
    echo then run this file again.
    pause
    exit /b 1
  )
)

echo.
echo Starting frontend at http://localhost:5173
echo Make sure the backend is running at http://localhost:8080
echo Press Ctrl+C to stop.
echo.
call npm run dev
