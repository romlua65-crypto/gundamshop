@echo off
cd /d "%~dp0"
call mvn test -Dheadless=false
pause
