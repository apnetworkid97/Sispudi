@echo off
setlocal
cd /d "%~dp0"

set "JDK_BIN=C:\Program Files\Java\jdk-26.0.2.1\bin"
if not exist "%JDK_BIN%\javac.exe" (
    set "JAVAC=javac"
    set "JAVA=java"
) else (
    set "JAVAC=%JDK_BIN%\javac.exe"
    set "JAVA=%JDK_BIN%\java.exe"
)

if not exist "out" mkdir "out"
echo Mengompilasi source Java...
powershell -NoProfile -Command "$base=(Get-Location).Path + '\'; Get-ChildItem -Path src -Recurse -Filter *.java | ForEach-Object { ($_.FullName.Replace($base,'')).Replace('\','/') } | Set-Content -Encoding ASCII sources.txt"
"%JAVAC%" -encoding UTF-8 -cp "lib\mysql-connector-j-8.4.0.jar" -d out @sources.txt
if errorlevel 1 (
    del sources.txt
    echo Kompilasi gagal!
    pause
    exit /b 1
)
del sources.txt

echo Menjalankan Simulasi Sistem Perpustakaan UNPAM...
"%JAVA%" -cp "out;lib\mysql-connector-j-8.4.0.jar" com.unpam.perpustakaan.Main
