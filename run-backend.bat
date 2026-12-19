@echo off
REM Starts all backend services in ONE terminal window (wrapper around run-backend.py).
REM
REM   run-backend.bat              MySQL + Mailpit + all six services
REM   run-backend.bat demo         in-memory H2 per service + Mailpit (data resets)
REM   run-backend.bat --skip-build reuse the jars already built (no Maven)
REM
REM Press Ctrl+C in this window to stop every backend service.
setlocal
cd /d "%~dp0"

where py >nul 2>nul
if not errorlevel 1 (
  py -3 run-backend.py %*
  if errorlevel 1 pause
  goto :done
)
where python >nul 2>nul
if not errorlevel 1 (
  python run-backend.py %*
  if errorlevel 1 pause
  goto :done
)

echo Python 3 was not found on PATH.
echo Install Python 3.9+ from https://www.python.org/downloads/ and tick
echo "Add python.exe to PATH", or run start-dev.bat instead.
pause

:done
endlocal
