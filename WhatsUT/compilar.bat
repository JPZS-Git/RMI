@echo off
rem Compila todos os arquivos .java de src para a pasta bin (so com o JDK, sem bibliotecas).
cd /d "%~dp0"
if exist bin rmdir /s /q bin
javac -encoding UTF-8 -d bin src\comum\*.java src\comunicacao\*.java src\servidor\*.java src\cliente\*.java
if errorlevel 1 (
    echo.
    echo Erro na compilacao.
) else (
    echo Compilacao concluida.
)
pause
