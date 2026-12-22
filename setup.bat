@echo off
cd /d "%~dp0"

if not exist lib\jars mkdir lib\jars

echo Downloading SQLite JDBC...
powershell -NoProfile -ExecutionPolicy Bypass -Command "$ErrorActionPreference='Stop'; Invoke-WebRequest 'https://repo1.maven.org/maven2/org/xerial/sqlite-jdbc/3.55.0.0/sqlite-jdbc-3.55.0.0.jar' -OutFile 'lib/jars/sqlite-jdbc-3.55.0.0.jar'"

if errorlevel 1 (
    echo Could not download SQLite JDBC.
    exit /b 1
)

echo Downloading FlatLaf...
powershell -NoProfile -ExecutionPolicy Bypass -Command "$ErrorActionPreference='Stop'; Invoke-WebRequest 'https://repo1.maven.org/maven2/com/formdev/flatlaf/3.8/flatlaf-3.8.jar' -OutFile 'lib/jars/flatlaf-3.8.jar'"

if errorlevel 1 (
    echo Could not download FlatLaf.
    exit /b 1
)

echo Dependencies ready.
