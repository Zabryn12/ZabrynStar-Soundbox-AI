@echo off
cd /d "%~dp0"
call gradlew.bat :app:testMerchantDebugUnitTest :app:assembleMerchantDebug
if errorlevel 1 exit /b 1
explorer app\build\outputs\apk\merchant\debug
