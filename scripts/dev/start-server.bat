@echo off
rem Installed in run\1.21.1 by the Windows runServer task.
rem The old JVM's stdin closes on shutdown. Give the replacement its own console.
setlocal
cd /d "%~dp0..\.." || exit /b 1
if exist "%~dp0..\Start-UHC-1.21.1.bat" (
    start "TC UHC 1.21.1" "%ComSpec%" /d /c call "%~dp0..\Start-UHC-1.21.1.bat"
) else (
    start "TC UHC 1.21.1" "%ComSpec%" /d /c call "%~dp0..\..\gradlew.bat" --console plain runServer
)
