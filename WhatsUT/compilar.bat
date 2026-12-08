@echo off
rem Compila todos os arquivos .java de src para bin (o FlatLaf entra no classpath).
setlocal enabledelayedexpansion
cd /d "%~dp0"
if exist fontes.txt del fontes.txt
rem Lista os fontes com "/" no lugar de "\" (dentro do arquivo de lista, o javac trata "\" como escape).
for /r src %%f in (*.java) do (
    set "arquivo=%%f"
    echo "!arquivo:\=/!">> fontes.txt
)
javac -encoding UTF-8 -cp lib\flatlaf-3.8.jar -d bin @fontes.txt
if errorlevel 1 (
    echo.
    echo Erro na compilacao.
) else (
    echo Compilacao concluida.
)
del fontes.txt
pause
