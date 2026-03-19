@echo off
setlocal

set "SCRIPT_DIR=%~dp0"
set "PS1_FILE=%SCRIPT_DIR%run-rpa.ps1"

if not exist "%PS1_FILE%" (
  echo ERROR: No se encontro el archivo "%PS1_FILE%"
  exit /b 1
)

powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%PS1_FILE%" %*
set "EXIT_CODE=%ERRORLEVEL%"

if not "%EXIT_CODE%"=="0" (
  echo.
  echo ERROR: La ejecucion finalizo con codigo %EXIT_CODE%
)

exit /b %EXIT_CODE%

