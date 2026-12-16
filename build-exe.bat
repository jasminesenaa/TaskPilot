@echo off
rem Builds dist\TaskPilot\TaskPilot.exe. Needs Windows, JDK 17 or newer, and Maven.
cd /d "%~dp0"
call mvn clean package || goto :failed
if exist dist rmdir /s /q dist
if exist dist goto :failed
mkdir target\app
copy target\taskpilot-1.0.0.jar target\app\ >nul || goto :failed
jpackage --type app-image --name TaskPilot --input target\app --main-jar taskpilot-1.0.0.jar --main-class taskpilot.Launcher --dest dist || goto :failed
echo.
echo Done. Run dist\TaskPilot\TaskPilot.exe
pause
exit /b 0
:failed
echo.
echo The build failed. Copy the messages above.
pause
exit /b 1
