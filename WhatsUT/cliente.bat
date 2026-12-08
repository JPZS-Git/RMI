@echo off
rem Abre a tela de login do cliente WhatsUT (pode abrir varias vezes para testar com varios usuarios).
cd /d "%~dp0"
java --enable-native-access=ALL-UNNAMED -cp "bin;lib\flatlaf-3.8.jar" whatsut.cliente.ClienteMain
