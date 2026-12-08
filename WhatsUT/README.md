# WhatsUT

Sistema de comunicação interpessoal (chat) em **Java RMI**, desenvolvido para a disciplina CC57E — Sistemas Distribuídos (UTFPR Medianeira).

## Estrutura

| Pasta | Conteúdo |
|---|---|
| `src/whatsut/comum` | Contrato entre cliente e servidor: interfaces remotas e classes que trafegam pela rede (vai para as duas máquinas) |
| `src/whatsut/servidor` | Servidor RMI: regras de negócio, estado em memória e tela de configuração |
| `src/whatsut/cliente` | Cliente RMI: conexão com o servidor, callback e telas |
| `bin` | Arquivos `.class` gerados pelo compilador (não editar) |
| `lib` | Biblioteca externa FlatLaf 3.8 (aparência das telas) |
| `docs/uml` | Diagramas UML |

## Requisitos

- JDK instalado nas máquinas do servidor e dos clientes (desenvolvido e testado com JDK 27).

## Compilar e executar (Windows)

1. **Compilar:** dê dois cliques em `compilar.bat`. Deve aparecer "Compilacao concluida."
2. **Servidor:** abra `servidor.bat`, confira a porta (padrão 1099) e clique em **Iniciar**.
3. **Clientes:** abra `cliente.bat` uma vez para cada usuário (pode abrir vários na mesma máquina para testar).
   Na tela de login, deixe `localhost` em **IP do servidor** e a porta 1099, escolha um nome e uma senha e clique em **Cadastrar**.
   Nas próximas vezes, use **Entrar**.

Se o seu JDK for antigo e mostrar "Unrecognized option: --enable-native-access", apague essa opção dos arquivos `servidor.bat` e `cliente.bat`.
Ela só serve para o JDK recente não mostrar um aviso sobre o FlatLaf.

## Em máquinas diferentes

O jeito mais simples é usar o **roteador do celular**: não precisa instalar nada, a rede da faculdade não atrapalha
(muitas bloqueiam a comunicação entre aparelhos) e o computador não ganha uma placa de rede a mais.

### Antes (uma vez)

1. Instale o JDK 17 ou mais novo na outra máquina (confira com `java -version`).
2. Copie a pasta `WhatsUT` inteira (com `lib`) para ela e rode `compilar.bat` **lá**.
   Assim cada máquina usa as classes do próprio JDK (evita o erro `UnsupportedClassVersionError`).
3. Faça um ensaio completo com os passos abaixo, para responder às perguntas do firewall antes da hora.

### Na hora

1. Ligue o roteador do celular e conecte as duas máquinas nele.
2. **Máquina do servidor:** no Prompt de Comando, rode `ipconfig` e anote o **Endereço IPv4** do Wi-Fi
   (por exemplo, `192.168.43.15`). O IP pode mudar cada vez que o roteador é ligado: confira sempre no dia.
3. **Máquina do servidor:** abra `servidor.bat`, preencha **IP do servidor** com esse endereço e clique em **Iniciar**.
   Pode abrir também um `cliente.bat` nela (com `localhost`).
4. **Outra máquina:** abra `cliente.bat`, coloque o IP anotado em **IP do servidor** (porta 1099) e clique em **Cadastrar**.
5. **Firewall:** quando o Windows perguntar, clique em **Permitir** (redes privadas) **nas duas máquinas**.

### Por que liberar o firewall nas duas

- O cliente conecta no servidor: no Registry (porta 1099) e no serviço, que usa uma porta escolhida pelo Java.
- O servidor também conecta de volta no cliente para entregar as mensagens (**callback**), em outra porta escolhida pelo Java.

Por isso liberar só a porta 1099 não basta: é preciso liberar o **programa Java**. Se a pergunta não aparecer, vá em
*Firewall do Windows Defender → Permitir um aplicativo* e marque o **Java (OpenJDK Platform binary)** em "Privada".

### Se der problema

| Sintoma | Causa provável | O que fazer |
|---|---|---|
| Erro de conexão ao clicar em Cadastrar | IP errado, servidor parado ou firewall do servidor | No cliente, rode `ping <IP do servidor>`; no PowerShell, `Test-NetConnection <IP do servidor> -Port 1099` |
| Entra, mas as mensagens não chegam | Callback bloqueado: firewall do cliente, ou o cliente anunciou o IP errado | Libere o Java no firewall do cliente; veja o caso de várias redes abaixo |
| `UnsupportedClassVersionError` | Classes compiladas com um JDK mais novo | Rode `compilar.bat` nessa máquina |
| Funciona em casa e não na faculdade | A rede bloqueia a comunicação entre aparelhos | Use o roteador do celular |

**Cliente com mais de uma rede** (VPN, VirtualBox, cabo e Wi-Fi juntos): o Java pode anunciar o IP errado no callback.
Edite o `cliente.bat` dessa máquina e acrescente o IP dela logo depois de `java`:

```
java -Djava.rmi.server.hostname=192.168.43.20 --enable-native-access=ALL-UNNAMED -cp "bin;lib\flatlaf-3.8.jar" whatsut.cliente.ClienteMain
```

Troque `192.168.43.20` pelo IPv4 do cliente (no `ipconfig` dele), ou desligue a rede extra.

### Máquinas em lugares diferentes (VPN)

Com Tailscale, ZeroTier ou Radmin VPN as máquinas se enxergam como se estivessem na mesma rede. Use os IPs **da VPN**:
no campo **IP do servidor** (nas duas telas) e no `-Djava.rmi.server.hostname` do `cliente.bat`, como acima.
