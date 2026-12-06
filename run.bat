@echo off
title SemantiHire Core Java Server
echo ==========================================================
echo   Starting SemantiHire Core Java REST Server (Port 8081)
echo ==========================================================
cd /d "%~dp0java-backend"
java -cp "bin;lib/*" com.aijobscreening.Main 8081
pause
