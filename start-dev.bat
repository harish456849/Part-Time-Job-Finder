@echo off
REM Starts the full PartTime microservice stack on Windows.
REM
REM   start-dev.bat         MySQL (persistent data) + Mailpit + all services + React
REM   start-dev.bat demo    In-memory H2 per service (no MySQL data) + Mailpit + React
REM
REM Requires: Docker Desktop, JDK 21, Maven, Node.js 18+, curl (built into Windows 10+).
setlocal EnableExtensions
cd /d "%~dp0"

set "PROFILE="
if /i "%~1"=="demo" set "PROFILE=--spring.profiles.active=demo"

where java >nul 2>nul
if errorlevel 1 (
  echo Java was not found on PATH. Install JDK 21 and reopen this window.
  pause
  exit /b 1
)
call mvn -v >nul 2>nul
if errorlevel 1 (
  echo Maven was not found on PATH. Install Maven and reopen this window.
  pause
  exit /b 1
)
where docker >nul 2>nul
if errorlevel 1 (
  echo Docker was not found on PATH. Install/start Docker Desktop and reopen this window.
  pause
  exit /b 1
)
where curl >nul 2>nul
if errorlevel 1 (
  echo WARNING: curl was not found. Startup waits will use fixed delays.
  set "HAS_CURL=0"
) else (
  set "HAS_CURL=1"
)

echo.
echo === Building backend modules ===
pushd backend
call mvn -B -q -DskipTests package
if errorlevel 1 (
  echo.
  echo Maven build failed. Fix the errors above and run this file again.
  popd
  pause
  exit /b 1
)
popd
echo Build OK.

echo.
echo === Starting containers ===
if defined PROFILE (
  echo DEMO mode: only Mailpit is needed ^(each service uses in-memory H2^).
  docker compose up -d mailpit
) else (
  docker compose up -d
  echo Waiting for MySQL to become healthy...
  call :waitmysql
  if errorlevel 1 (
    echo.
    echo MySQL did not become healthy. Check: docker compose logs mysql
    echo Make sure Docker Desktop is running.
    pause
    exit /b 1
  )
  echo MySQL is healthy.
)

echo.
echo === Starting config-server on http://localhost:8888 ===
start "PT config-server" /D "%~dp0backend" cmd /k "java -Xmx256m -jar config-server\target\config-server-0.0.1-SNAPSHOT.jar"
call :waiturl http://localhost:8888/actuator/health

echo === Starting discovery-server (Eureka) on http://localhost:8761 ===
start "PT discovery-server" /D "%~dp0backend" cmd /k "java -Xmx256m -jar discovery-server\target\discovery-server-0.0.1-SNAPSHOT.jar"
call :waiturl http://localhost:8761/actuator/health

echo === Starting auth-service on http://localhost:8081 ===
start "PT auth-service" /D "%~dp0backend" cmd /k "java -Xmx256m -jar auth-service\target\auth-service-0.0.1-SNAPSHOT.jar %PROFILE%"
call :waiturl http://localhost:8081/api/health

echo === Starting job-service on http://localhost:8082 ===
start "PT job-service" /D "%~dp0backend" cmd /k "java -Xmx256m -jar job-service\target\job-service-0.0.1-SNAPSHOT.jar %PROFILE%"
call :waiturl http://localhost:8082/api/health

echo === Starting application-service on http://localhost:8083 ===
start "PT application-service" /D "%~dp0backend" cmd /k "set MAIL_ENABLED=true&& java -Xmx256m -jar application-service\target\application-service-0.0.1-SNAPSHOT.jar %PROFILE%"
call :waiturl http://localhost:8083/api/health

echo === Starting api-gateway on http://localhost:8080 ===
start "PT api-gateway" /D "%~dp0backend" cmd /k "java -Xmx256m -jar api-gateway\target\api-gateway-0.0.1-SNAPSHOT.jar"
call :waiturl http://localhost:8080/api/health

echo === Waiting for the gateway to reach job-service ===
call :waiturl http://localhost:8080/api/jobs

echo.
echo === Starting frontend on http://localhost:5173 ===
start "PT frontend" /D "%~dp0frontend" cmd /k "if not exist node_modules\vite call npm install & call npm run dev"

echo.
echo ============================================================
echo   App:        http://localhost:5173
echo   API:        http://localhost:8080/api
echo   Mail inbox: http://localhost:8025   (application emails)
echo   Eureka:     http://localhost:8761
echo   Config:     http://localhost:8888
echo.
if defined PROFILE echo   Mode:       DEMO (H2 - data resets on restart)
if not defined PROFILE echo   Mode:       MySQL on port 3307 (schemas parttime_auth/job/application)
echo.
echo Six backend windows were opened. Close them (or press Ctrl+C
echo in each) to stop the services. Stop containers with:
echo   docker compose stop
echo ============================================================
echo.
pause
endlocal
exit /b 0

REM ---------------------------------------------------------------------------

:waitmysql
set /a TRIES=0
:mysql_loop
set "STATUS=starting"
for /f "delims=" %%s in ('docker inspect --format "{{.State.Health.Status}}" parttime-mysql 2^>nul') do set "STATUS=%%s"
if /i "%STATUS%"=="healthy" exit /b 0
set /a TRIES+=1
if %TRIES% GEQ 90 exit /b 1
timeout /t 2 /nobreak >nul
goto mysql_loop

:waiturl
if "%HAS_CURL%"=="0" (
  timeout /t 15 /nobreak >nul
  exit /b 0
)
set "URL=%~1"
set /a TRIES=0
:url_loop
curl -sf "%URL%" >nul 2>nul
if not errorlevel 1 (
  echo   ready: %URL%
  exit /b 0
)
set /a TRIES+=1
if %TRIES% GEQ 90 (
  echo   WARNING: timed out waiting for %URL%
  exit /b 1
)
timeout /t 1 /nobreak >nul
goto url_loop
