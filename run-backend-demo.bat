@echo off
REM Convenience wrapper: starts the whole microservice stack with in-memory H2
REM databases, so you do not need MySQL. Data resets on every restart.
call "%~dp0start-dev.bat" demo
