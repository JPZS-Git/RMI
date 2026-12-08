@echo off
rem Abre a tela de login do cliente WhatsUT (pode abrir varias vezes para testar com varios usuarios).
cd /d "%~dp0"
java -cp bin cliente.TelaLogin
