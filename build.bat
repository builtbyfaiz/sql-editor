@echo off
cd /d "%~dp0"

if not exist lib\jars\sqlite-jdbc-3.55.0.0.jar (
    echo Missing dependencies. Run setup.bat first.
    exit /b 1
)
if not exist lib\jars\flatlaf-3.8.jar (
    echo Missing dependencies. Run setup.bat first.
    exit /b 1
)

if not exist out mkdir out
del /q out\*.class >nul 2>nul

javac -encoding UTF-8 -cp "lib/jars/*" -d out src\*.java
if errorlevel 1 (
    echo Build failed.
    exit /b 1
)

echo Build successful.
