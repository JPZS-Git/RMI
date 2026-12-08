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

## Aviso: duas máquinas por VPN (Radmin, Hamachi, ZeroTier...)

Com VPN, cada máquina tem pelo menos duas redes (a VPN e o Wi-Fi ou cabo). Por isso o Java quase sempre anuncia o IP errado no callback.

**Sintoma:** o login funciona, mas logo depois o log do servidor mostra `fulano caiu (não respondeu ao callback).`. Mensagens, listas e arquivos não chegam a esse cliente.

**Regra de ouro:** cada máquina informa **o próprio IP da VPN**, nunca o da outra.

| Onde | O que preencher |
|---|---|
| Tela do servidor: **IP do servidor** | o IP da VPN da máquina do servidor |
| Tela de login: **Servidor (IP)** | o IP da VPN da máquina do servidor |
| `cliente.bat`: `-Djava.rmi.server.hostname` | o IP da VPN **da máquina onde o cliente roda** |

### Passo a passo

Nos exemplos, o servidor está em `26.10.20.30` e o cliente da outra máquina em `26.40.50.60`.

1. **Descubra o IP da VPN em cada máquina.** Ele aparece no próprio programa da VPN. Também dá para ver pelo terminal:

   ```
   ipconfig
   ```

   Procure o adaptador da VPN (por exemplo, "Radmin VPN") e anote o "Endereço IPv4".

2. **Libere o Java no firewall de cada máquina.** Abra o PowerShell **como administrador** e descubra onde está o `java.exe`:

   ```
   (Get-Command java).Source
   ```

   Depois crie a regra, trocando o caminho pelo que apareceu:

   ```
   New-NetFirewallRule -DisplayName "Java RMI WhatsUT" -Direction Inbound -Action Allow -Profile Any -Program "C:\Program Files\Eclipse Adoptium\jdk-25.0.2.10-hotspot\bin\java.exe"
   ```

   A regra é pelo programa, e não por porta, porque o RMI usa uma porta aleatória para o serviço e para o callback. `-Profile Any` é necessário porque o Windows costuma classificar a rede da VPN como "Pública".

3. **Teste se uma máquina enxerga a outra.** Em cada máquina, rode `ping` com o IP da outra:

   ```
   ping 26.10.20.30
   ```

   Na máquina do cliente, com o servidor já iniciado, confira também a porta do registro:

   ```
   Test-NetConnection 26.10.20.30 -Port 1099
   ```

   O esperado é `TcpTestSucceeded : True`.

4. **Na máquina do servidor:** abra o `servidor.bat`, preencha **IP do servidor** com `26.10.20.30` e clique em **Iniciar**.

5. **Em cada máquina que roda cliente:** edite o `cliente.bat` com o IP **dela**. Na máquina `26.40.50.60`, fica assim:

   ```
   @echo off
   cd /d "%~dp0"
   java -Djava.rmi.server.hostname=26.40.50.60 -cp bin cliente.TelaLogin
   ```

   Se a máquina do servidor também rodar um cliente, o `cliente.bat` dela leva `26.10.20.30`.

6. **Na tela de login:** preencha **Servidor (IP)** com `26.10.20.30` e a porta `1099`.

7. **Confira no log do servidor:** deve aparecer `fulano entrou.` sem o `caiu` logo depois.

> O IP no `cliente.bat` vale só para aquela máquina. Antes de enviar o projeto para o git, volte a linha para `java -cp bin cliente.TelaLogin`, ou cada pessoa ajusta o seu.

Os arquivos recebidos vão para a pasta `WhatsUT\recebidos` **da máquina de quem recebe**. Eles são salvos sozinhos: na conversa aparece a linha `arquivo recebido: nome`.
