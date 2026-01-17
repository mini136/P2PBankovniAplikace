@echo off
REM Stress Test - bombarduje server příkazy

echo ========================================
echo   P2P Bank Node - Stress Test
echo ========================================
echo.

if not exist "target\classes\cz\spsejecna\pv\banknode\StressTest.class" (
    echo Compiling stress test...
    call mvn test-compile
    if errorlevel 1 (
        echo ERROR: Compilation failed!
        pause
        exit /b 1
    )
)

echo.
echo WARNING: Make sure the bank server is RUNNING before starting the test!
echo Press Ctrl+C to stop the test at any time.
echo.
pause

echo.
echo Starting stress test...
echo.

java -cp "target/test-classes;target/classes;%USERPROFILE%\.m2\repository\org\xerial\sqlite-jdbc\3.44.1.0\sqlite-jdbc-3.44.1.0.jar;%USERPROFILE%\.m2\repository\com\google\code\gson\gson\2.10.1\gson-2.10.1.jar" cz.spsejecna.pv.banknode.StressTest

echo.
echo Test completed!
pause
