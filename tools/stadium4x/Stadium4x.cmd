@echo off
setlocal
"%~dp0runtime\python.exe" -u "%~dp0builder.py"
set "rc=%errorlevel%"
pause
exit /b %rc%
