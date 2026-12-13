@echo off
setlocal
set "ROOT=%~dp0.."
java --module-path "%ROOT%\javafx-sdk-21.0.2\lib" --add-modules javafx.controls,javafx.fxml -jar "%ROOT%\build\jar\SecurePassVault.jar"
exit /b %errorlevel%
