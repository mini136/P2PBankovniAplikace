@echo off
REM Build script pro Windows

echo ========================================
echo   P2P Bank Node - Build Script
echo ========================================
echo.

echo Cleaning previous build...
call mvn clean

echo.
echo Building project...
call mvn package -DskipTests

if %ERRORLEVEL% EQU 0 (
    echo.
    echo ========================================
    echo   Build successful!
    echo ========================================
    echo.
    echo Executable JAR: target\p2p-bank-node-1.0.0.jar
    echo.
    echo To run:
    echo   java -jar target\p2p-bank-node-1.0.0.jar
    echo.
) else (
    echo.
    echo ========================================
    echo   Build failed!
    echo ========================================
    echo.
)

pause
