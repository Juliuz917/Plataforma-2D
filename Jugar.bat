@echo off
chcp 65001 >nul
title Dungeons ^& Raids - Plataforma 2D

echo ==========================================
echo    DUNGEONS ^& RAIDS - PLATAFORMA 2D
echo ==========================================
echo.
echo Iniciando juego...
echo.

set "JAVA_PATH=C:\Program Files\Common Files\Oracle\Java\javapath\java.exe"
set "CP=C:\Users\Julian\AppData\Local\Temp\opencode\plataforma2d-juice-verify"
set "MAIN_CLASS=Juego.Juego"

if not exist "%JAVA_PATH%" (
    echo ERROR: No se encuentra Java en %JAVA_PATH%
    echo Instala Java 17+ o actualiza la ruta en este archivo.
    pause
    exit /b 1
)

if not exist "%CP%" (
    echo ERROR: No se encuentran las clases compiladas en %CP%
    echo Ejecuta primero: Compilar.bat
    pause
    exit /b 1
)

echo Iniciando Dungeons ^& Raids...
"%JAVA_PATH%" -Xmx1g -cp "%CP%" %MAIN_CLASS%

echo.
echo Juego finalizado.
pause