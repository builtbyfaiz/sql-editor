@echo off
cd /d "%~dp0"

call build.bat
if errorlevel 1 exit /b 1

java --enable-native-access=ALL-UNNAMED -cp "out;lib/jars/*" Main
