@echo off
rem Windows counterpart of restart-server.sh.
rem
rem UhcGameManager.regenerateTerrain() launches this (via `cmd /c`) with the
rem current server PID as %1, then stops the server. We wait for that process to
rem die, then hand off to start-server.bat.
rem
rem Gradle installs this and scripts\dev\start-server.bat in run\1.21.1 on Windows.
rem For a standalone server put this file next to server.properties and create
rem start-server.bat in the same directory with your own launch command, e.g.
rem     @echo off
rem     cd /d "%~dp0"
rem     java -Xmx4G -jar fabric-server-launch.jar nogui

setlocal
set "DIR=%~dp0"
set "PID_FILE=%DIR%server.pid"
set "LOG_FILE=%DIR%regen-restart.log"
set "OLD_PID=%~1"

echo [%DATE% %TIME%] regen restart helper started (old pid=%OLD_PID%)>>"%LOG_FILE%"

rem Java starts this helper with redirected stdin, which breaks the timeout command.
rem Wait for the actual server process to release session.lock before relaunching.
powershell.exe -NoProfile -NonInteractive -Command "$ErrorActionPreference='Stop'; if (!$env:OLD_PID) { Start-Sleep -Seconds 2 } else { $old = Get-Process -Id ([int]$env:OLD_PID) -ErrorAction SilentlyContinue; if ($old) { $old.WaitForExit() } }" >>"%LOG_FILE%" 2>&1
if errorlevel 1 exit /b 1
if exist "%PID_FILE%" del /q "%PID_FILE%"

if not exist "%DIR%start-server.bat" (
    echo [%DATE% %TIME%] ERROR: start-server.bat not found in %DIR%>>"%LOG_FILE%"
    echo The server was stopped for terrain regeneration but cannot be restarted:>>"%LOG_FILE%"
    echo create start-server.bat next to this file.>>"%LOG_FILE%"
    exit /b 1
)

echo [%DATE% %TIME%] starting server>>"%LOG_FILE%"
call "%DIR%start-server.bat" >>"%LOG_FILE%" 2>&1
endlocal
