#!/bin/sh
# Abre a tela de login do cliente WhatsUT (pode abrir várias vezes para testar com vários usuários).
cd "$(dirname "$0")"
java -cp bin cliente.TelaLogin
