#!/bin/sh
# Compila todos os arquivos .java de src para a pasta bin (só com o JDK, sem bibliotecas).
cd "$(dirname "$0")"
rm -rf bin
javac -encoding UTF-8 -d bin src/comum/*.java src/comunicacao/*.java src/servidor/*.java src/cliente/*.java \
    && echo "Compilação concluída."
