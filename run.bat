@echo off
rem Catch The Challenge: Cognitive Skills and Brain Training Assessment Platform
rem SIMATS Engineering - Course: CSA0921 Programming in Java - Capstone Team 5

echo ==========================================================================
echo  Starting Catch The Challenge: Cognitive Skills ^& Brain Training Game...
echo  Course: CSA0921 Programming in Java ^| Slot C ^| Capstone Team 5
echo ==========================================================================

if exist "%~dp0CatchTheChallenge.jar" (
    java -jar "%~dp0CatchTheChallenge.jar"
) else (
    java -cp "%~dp0bin" ui.App
)

if %ERRORLEVEL% NEQ 0 (
    echo.
    echo Please ensure Java 21+ is installed and configured on your PATH.
    pause
)
