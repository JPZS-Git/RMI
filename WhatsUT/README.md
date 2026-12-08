# WhatsUT

Chat em Java RMI com conversa privada, grupos, envio de arquivos e banimento. Usa só o JDK 17 ou mais novo (Swing com tema Nimbus), sem bibliotecas externas.

## Pastas

| Pasta | Conteúdo |
|---|---|
| `src/comunicacao` | O RMI: interfaces remotas `ServicoChat` e `ClienteCallback` (o contrato) e `ConexaoRmi` (publicar, procurar e tirar do ar) |
| `src/comum` | Objetos que viajam pela rede (`Mensagem`, `UsuarioInfo`, `GrupoInfo`, `RegraSucessao`, `ChatException`), a `Criptografia` da senha e o `Visual` das telas |
| `src/servidor` | `ServicoChatImpl` (regras e dados em memória), `FilaDeAvisos` (callbacks), `TelaServidor` e as classes de dados |
| `src/cliente` | `TelaLogin`, `TelaPrincipal` e `ClienteCallbackImpl` |
| `testes` | Teste automático `TesteWhatsUT` (sem telas) |

## Compilar e rodar

No Windows, dê dois cliques nos arquivos `.bat`. No Linux ou macOS, rode os `.sh` no terminal.

1. `compilar.bat` compila tudo para a pasta `bin`.
2. `servidor.bat` abre a tela do servidor. Clique em **Iniciar**. A porta padrão é 1099.
3. `cliente.bat` abre a tela de login. Abra quantas quiser para testar com vários usuários. Na primeira vez, use **Cadastrar**; depois, **Entrar**.

Os arquivos recebidos são salvos na pasta `recebidos`, criada onde o cliente foi aberto.

## Rodar em duas máquinas

1. **Na máquina do servidor:**
   - descubra o IP dela na rede (`ipconfig` no Windows, `ip addr` no Linux), por exemplo `192.168.0.10`;
   - na tela do servidor, preencha **IP do servidor** com esse IP antes de clicar em **Iniciar**. É o endereço que vai dentro dos stubs entregues aos clientes.
2. **Na máquina do cliente:** na tela de login, preencha **Servidor (IP)** com o IP do servidor e a mesma porta.
3. **Firewall:** libere o Java no firewall **nas duas máquinas** (no Windows, aceite o aviso "Permitir acesso" na primeira execução). O servidor precisa receber conexões na porta escolhida e numa porta aleatória do serviço. O cliente também recebe conexões, porque o servidor chama o callback dele para entregar mensagens.
4. **Cliente com mais de uma rede** (Wi-Fi e cabo, VPN, máquina virtual): o Java pode anunciar o IP errado no callback. Nesse caso, edite o `cliente.bat` informando o IP do cliente:

   ```
   java -Djava.rmi.server.hostname=192.168.0.20 -cp bin cliente.TelaLogin
   ```

   Sintoma desse problema: o login funciona, mas as mensagens e as listas não chegam.

## Teste automático

Depois de compilar, rode na pasta `WhatsUT`:

```
javac -encoding UTF-8 -cp bin -d bin testes/TesteWhatsUT.java
java -cp bin TesteWhatsUT
```

O teste sobe um servidor na porta 1199 e usa clientes de verdade por RMI. Ele confere:
- cadastro, login e as recusas do login;
- mensagens privadas e de grupo;
- arquivos: o limite de tamanho e o destinatário offline;
- pedidos de entrada em grupo;
- banimento do grupo e da aplicação;
- as três regras de saída do admin;
- o aviso de servidor encerrando.

Cada item mostra `OK` ou `FALHOU`, e o teste termina com `RESULTADO: TUDO OK`.
