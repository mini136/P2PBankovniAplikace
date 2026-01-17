@echo off
REM Run script pro Windows

echo ========================================
echo   P2P Bank Node - Starting...
echo ========================================
echo.

if not exist "target\p2p-bank-node-1.0.0.jar" (
    echo ERROR: JAR file not found!
    echo Please run build.bat first.
    echo.
    pause
    exit /b 1
)

echo Starting Bank Node...
echo.

java -Dfile.encoding=UTF-8 -jar target\p2p-bank-node-1.0.0.jar

pause
