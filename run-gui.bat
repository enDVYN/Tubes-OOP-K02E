@echo off
cd /d "%~dp0"
if not exist bin mkdir bin
javac -d bin -sourcepath src src\Main.java
if errorlevel 1 (
    echo Compile gagal. Pastikan JDK 17+ sudah terpasang dan javac ada di PATH.
    pause
    exit /b 1
)
java -cp bin Main --gui
