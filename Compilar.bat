@echo off
setlocal enabledelayedexpansion
chcp 65001 >nul
title Compilando Dungeons ^& Raids

echo ==========================================
echo    COMPILANDO DUNGEONS ^& RAIDS
echo ==========================================
echo.

set "JAVA_PATH=C:\Program Files\Common Files\Oracle\Java\javapath\javac.exe"
set "SRC_DIR=src"
set "OUT_DIR=C:\Users\Julian\AppData\Local\Temp\opencode\plataforma2d-juice-verify"

if not exist "%JAVA_PATH%" (
    echo ERROR: No se encuentra javac en %JAVA_PATH%
    pause
    exit /b 1
)

if not exist "%SRC_DIR%" (
    echo ERROR: No se encuentra la carpeta src
    pause
    exit /b 1
)

echo Compilando...
set "FILES="
for /r "%SRC_DIR%" %%f in (*.java) do (
    set "FILES=!FILES! "%%f""
)
"%JAVA_PATH%" -encoding UTF-8 -d "%OUT_DIR%" !FILES!

if errorlevel 1 (
    echo.
    echo ==========================================
    echo    ERROR EN COMPILACION (Exit %ERRORLEVEL%)
    echo ==========================================
) else (
    echo.
    echo ==========================================
    echo    COMPILACION EXITOSA (Exit 0)
    echo ==========================================
    echo.
    echo Puedes ejecutar el juego con: Jugar.bat
)

pause