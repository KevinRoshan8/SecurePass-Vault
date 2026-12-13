@echo off
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0build_jar.ps1"
exit /b %errorlevel%
