@echo off
rem Abre a tela do servidor WhatsUT.
cd /d "%~dp0"
java --enable-native-access=ALL-UNNAMED -cp "bin;lib\flatlaf-3.8.jar" whatsut.servidor.ServidorMain
