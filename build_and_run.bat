@echo off
title SemantiHire Build and Run
echo ==========================================================
echo   Compiling Core Java REST Server...
echo ==========================================================
cd /d "%~dp0java-backend"
javac -cp "lib/*" -d bin src/com/aijobscreening/model/*.java src/com/aijobscreening/util/*.java src/com/aijobscreening/database/*.java src/com/aijobscreening/auth/*.java src/com/aijobscreening/ai/*.java src/com/aijobscreening/service/*.java src/com/aijobscreening/controller/*.java src/com/aijobscreening/Main.java

if %ERRORLEVEL% NEQ 0 (
    echo [ERROR] Compilation failed!
    pause
    exit /b %ERRORLEVEL%
)

echo ==========================================================
echo   Starting SemantiHire Core Java Server on Port 8081...
echo ==========================================================
java -cp "bin;lib/*" com.aijobscreening.Main 8081
pause
