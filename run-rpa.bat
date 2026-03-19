@echo off
setlocal

set "SCRIPT_DIR=%~dp0"
set "LAUNCHER=%SCRIPT_DIR%scripts\run-rpa.bat"

if not exist "%LAUNCHER%" (
  echo ERROR: No se encontro "%LAUNCHER%"
  exit /b 1
)

call "%LAUNCHER%" %*
exit /b %ERRORLEVEL%

