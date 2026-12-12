@echo off
cd /d "%~dp0"
call gradlew.bat :app:testDebugUnitTest :app:assembleDebug
if errorlevel 1 (echo BUILD FAILED & pause & exit /b 1)
echo APK: app\build\outputs\apk\debug\app-debug.apk
pause
