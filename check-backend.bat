@echo off
REM Quick check of the PartTime microservice API.
REM Run this while the stack is up (start-dev.bat).
setlocal
echo === PartTime diagnostics ===
echo Gateway API base: http://localhost:8080/api
echo.

where curl >nul 2>nul
if errorlevel 1 (
  echo curl was not found. Windows 10/11 normally includes curl.exe.
  echo Open http://localhost:8080/api/health in a browser instead.
  goto end
)

echo --- Through the gateway (port 8080) ---
call :check "http://localhost:8080/api/health"
call :check "http://localhost:8080/api/jobs"
call :check "http://localhost:8080/api/meta"
call :check "http://localhost:8080/api/auth/csrf"

echo.
echo --- Services directly (used by start-dev.bat) ---
call :check "http://localhost:8888/actuator/health"
call :check "http://localhost:8761/actuator/health"
call :check "http://localhost:8081/api/health"
call :check "http://localhost:8082/api/health"
call :check "http://localhost:8083/api/health"

echo.
echo Expected: 200 for every URL above.
echo 404/000 through 8080 means the gateway or a downstream service is down.
echo If Eureka is up, inspect registered services at http://localhost:8761
echo Do not open http://localhost:8080/ - the API has no homepage.
echo For the UI use http://localhost:5173 (npm run dev), not port 8080.
goto end

:check
curl -s -o nul -w "%~1  -^> HTTP %%{http_code}\n" "%~1"
exit /b 0

:end
echo.
echo === Processes listening on the service ports ===
netstat -ano | findstr ":8080 :8081 :8082 :8083 :8761 :8888"
echo.
pause
