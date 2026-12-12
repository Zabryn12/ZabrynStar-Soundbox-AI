@echo off
cd /d "%~dp0"
call gradlew.bat :app:testOwnerDebugUnitTest :app:assembleOwnerDebug
if errorlevel 1 exit /b 1
explorer app\build\outputs\apk\owner\debug
