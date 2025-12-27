@echo off
echo ========================================
echo Generando paquete ejecutable de Inventario
echo ========================================

REM Limpiar y compilar el proyecto
echo.
echo [1/2] Compilando proyecto y copiando dependencias...
call mvnw clean package
if %errorlevel% neq 0 (
    echo Error al compilar el proyecto
    pause
    exit /b %errorlevel%
)

REM Crear ejecutable con jpackage
echo.
echo [2/2] Generando paquete de aplicacion con jpackage...
jpackage --type app-image ^
         --name "InventarioConstruYa" ^
         --app-version "1.0" ^
         --vendor "Ferreteria Construya" ^
         --icon src\main\resources\img\construyaLogo.ico ^
         --input target ^
         --main-jar Inventario-1.0-SNAPSHOT.jar ^
         --main-class org.example.inventario.HelloApplication ^
         --java-options "-Dfile.encoding=UTF-8" ^
         --java-options "--module-path=$APPDIR\libs" ^
         --java-options "--add-modules=javafx.controls,javafx.fxml,javafx.graphics,javafx.base" ^
         --dest .

if %errorlevel% neq 0 (
    echo.
    echo Error al generar paquete
    echo Verifica que tengas JDK 17 o superior instalado
    pause
    exit /b %errorlevel%
)

echo.
echo ========================================
echo Paquete generado exitosamente!
echo Ubicacion: InventarioConstruYa\
echo Ejecuta: InventarioConstruYa\InventarioConstruYa.exe
echo ========================================
echo.
echo Puedes copiar toda la carpeta InventarioConstruYa a cualquier ubicacion
pause
