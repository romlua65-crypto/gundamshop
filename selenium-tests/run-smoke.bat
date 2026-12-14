@echo off
cd /d "%~dp0"
call mvn test -Dgroups=smoke
pause
