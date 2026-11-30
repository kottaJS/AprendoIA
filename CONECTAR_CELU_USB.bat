@echo off
echo ====================================================
echo   CONECTANDO CELULAR POR USB AL BACKEND (PUERTO 8080)
echo ====================================================
echo.

set "ADB_EXE="
where adb >nul 2>nul
if %errorlevel%==0 (
    set "ADB_EXE=adb"
) else if exist "%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe" (
    set "ADB_EXE=%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe"
) else if exist "C:\Android\Sdk\platform-tools\adb.exe" (
    set "ADB_EXE=C:\Android\Sdk\platform-tools\adb.exe"
) else (
    echo [ERROR] No se encontro adb.exe en este PC.
    echo Instala Android Studio o verifica que el SDK este instalado.
    pause
    exit /b 1
)

echo Usando ADB: "%ADB_EXE%"
echo.
"%ADB_EXE%" devices
echo.
echo Creando tunel USB puerto 8080 hacia el PC...
"%ADB_EXE%" reverse tcp:8080 tcp:8080
if %errorlevel%==0 (
    echo.
    echo [LISTO] Tunel USB activado con exito!
    echo Ya puedes abrir la app en tu celular y presionar "Reintentar conexion".
) else (
    echo.
    echo [ERROR] No se detecto celular con Depuracion USB activada.
    echo Revisa el cable USB y acepta "Permitir depuracion USB" en la pantalla del celular.
)
echo.
pause
