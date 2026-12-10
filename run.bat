@echo off
cd /d "%~dp0"
echo ============================================
echo   TrendForge - AI Trend Copier
echo ============================================
echo.

if not exist out mkdir out

echo [1/3] Compiling Java backend...
javac -d out src\trendforge\*.java
if errorlevel 1 (
    echo.
    echo Compilation FAILED - fix the errors above.
    pause
    exit /b 1
)

echo [2/3] Starting server at http://localhost:8080 ...
echo       (press Ctrl+C here to stop the app)
echo.
start "" http://localhost:8080
java -cp out trendforge.Main

pause
