import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.util.ArrayList;
import java.util.List;

import cliente.TelaPrincipal;
import comum.ChatException;
import comum.Criptografia;
import comum.GrupoInfo;
import comum.Mensagem;
import comum.RegraSucessao;
import comum.UsuarioInfo;
import comunicacao.ClienteCallback;
import comunicacao.ConexaoRmi;
import comunicacao.ServicoChat;
import servidor.PedidoBanimento;
import servidor.ServicoChatImpl;
import servidor.TelaServidor;

// Teste sem janela: sobe o servidor, conecta clientes pelas interfaces remotas e confere cada funcionalidade.
public class TesteWhatsUT {

    private static final int PORTA = 1199;
    private static int falhas = 0;

    // Cliente de teste: um callback de verdade (objeto remoto) que só anota os avisos recebidos.
    static class ClienteDeTeste extends UnicastRemoteObject implements ClienteCallback {

        private static final long serialVersionUID = 1L;
        private final List<String> eventos = new ArrayList<>();
        private volatile List<GrupoInfo> ultimosGrupos = new ArrayList<>();

        // Cria-se e exporta-se o callback de teste.
        ClienteDeTeste() throws RemoteException {
            super();
        }

        // Anota-se um evento e acorda-se quem está esperando por ele.
        private synchronized void anotar(String evento) {
            eventos.add(evento);
            notifyAll();
        }

        // Espera-se (até 3 s) um evento que contenha o trecho; o evento encontrado é consumido.
        synchronized boolean esperar(String trecho) throws InterruptedException {
            long limite = System.currentTimeMillis() + 3000;
            while (System.currentTimeMillis() < limite) {
                for (int indice = 0; indice < eventos.size(); indice++) {
                    if (eventos.get(indice).contains(trecho)) {
                        eventos.remove(indice);
                        return true;
                    }
                }
                wait(100);
            }
            return false;
        }

        // Anota-se a mensagem recebida.
        @Override
        public void receberMensagem(Mensagem mensagem) {
            anotar("mensagem " + mensagem.getRemetente() + ": " + mensagem.getTexto());
        }

        // Anota-se o arquivo recebido e o tamanho dele.
        @Override
        public void receberArquivo(String remetente, String nomeArquivo, byte[] conteudo) {
            anotar("arquivo " + nomeArquivo + " " + conteudo.length + " bytes");
        }

        // Anota-se a lista de usuários que chegou (só os nomes).
        @Override
        public void usuariosAtualizados(List<UsuarioInfo> usuarios) {
            List<String> nomes = new ArrayList<>();
            for (UsuarioInfo usuario : usuarios) {
                nomes.add(usuario.getNome());
            }
            anotar("usuarios " + nomes);
        }

        // Guarda-se a lista de grupos mais recente.
        @Override
        public void gruposAtualizados(List<GrupoInfo> grupos) {
            ultimosGrupos = grupos;
            anotar("grupos");
        }

        // Anota-se o pedido de entrada recebido pelo admin.
        @Override
        public void novoPedidoEntrada(String nomeGrupo, String solicitante) {
            anotar("pedido " + nomeGrupo + " " + solicitante);
        }

        // Anota-se o aviso em texto.
        @Override
        public void aviso(String texto) {
            anotar("aviso " + texto);
        }

        // Anota-se o banimento da aplicação.
        @Override
        public void banidoDaAplicacao(String motivo) {
            anotar("banido " + motivo);
        }

        // Anota-se que o servidor vai parar.
        @Override
        public void servidorEncerrando() {
            anotar("encerrando");
        }

        // Responde-se ao ping sem fazer nada.
        @Override
        public void ping() {
        }
    }

    // Tela do servidor que guarda os pedidos de banimento, para o teste fazer o papel do operador.
    static class TelaDeTeste extends TelaServidor {

        private volatile List<PedidoBanimento> ultimosPedidos = new ArrayList<>();

        // Guarda-se a lista de pedidos antes de mostrá-la na tela.
        @Override
        public void atualizarPedidos(List<PedidoBanimento> pedidos) {
            ultimosPedidos = pedidos;
            super.atualizarPedidos(pedidos);
        }
    }

    // Roda-se o roteiro completo de testes.
    public static void main(String[] argumentos) throws Exception {
        TelaDeTeste tela = new TelaDeTeste();
        ServicoChatImpl servidor = tela.iniciarServidor("", PORTA);
        servidor.definirLimiteArquivo(1024 * 1024);
        ServicoChat servico = ConexaoRmi.procurar("localhost", PORTA);
        ClienteDeTeste ana = new ClienteDeTeste();
        ClienteDeTeste bruno = new ClienteDeTeste();
        ClienteDeTeste carla = new ClienteDeTeste();
        ClienteDeTeste davi = new ClienteDeTeste();

        titulo("1) Cadastro e login");
        String tokenAna = cadastrarEEntrar(servico, "Ana", "senha1", ana);
        String tokenBruno = cadastrarEEntrar(servico, "Bruno", "senha2", bruno);
        String tokenCarla = cadastrarEEntrar(servico, "Carla", "senha3", carla);
        servico.cadastrar("Davi", cifrar(servico, "senha4"));
        verificar("três logins devolvem token", tokenAna != null && tokenBruno != null && tokenCarla != null);
        verificar("lista de usuários chega por callback", ana.esperar("usuarios [Ana, Bruno, Carla, Davi]"));

        titulo("2) Recusas no cadastro e no login");
        esperarErro("senha errada", () -> servico.login("Ana", cifrar(servico, "errada"), ana), "Usuário ou senha incorretos");
        esperarErro("usuário inexistente", () -> servico.login("Zeca", cifrar(servico, "x"), ana), "Usuário ou senha incorretos");
        esperarErro("nome repetido (ignora maiúsculas)", () -> servico.cadastrar("ANA", cifrar(servico, "x")), "já está em uso");
        esperarErro("conta já online em outro lugar", () -> servico.login("ana", cifrar(servico, "senha1"), new ClienteDeTeste()), "já está online");

        titulo("3) Token inválido");
        esperarErro("token inválido recusado", () -> servico.enviarPrivado("token-falso", "Bruno", "oi"), "Sessão inválida");

        titulo("4) Chat privado");
        servico.enviarPrivado(tokenAna, "Bruno", "Olá, Bruno!");
        verificar("Bruno recebe a mensagem por callback", bruno.esperar("mensagem Ana: Olá, Bruno!"));
        verificar("Ana recebe a confirmação por callback", ana.esperar("mensagem Ana: Olá, Bruno!"));
        verificar("histórico guardado no servidor", servico.historicoPrivado(tokenBruno, "ana").size() == 1);
        servico.enviarPrivado(tokenAna, "Davi", "Oi, Davi! Você estava offline.");

        titulo("5) Envio de arquivo");
        esperarErro("arquivo acima do limite", () -> servico.enviarArquivo(tokenAna, "Bruno", "grande.bin", new byte[1024 * 1024 + 1]), "maior que o limite");
        esperarErro("arquivo para quem está offline", () -> servico.enviarArquivo(tokenAna, "Davi", "nota.txt", new byte[3]), "está offline");
        servico.enviarArquivo(tokenAna, "Bruno", "nota.txt", new byte[] {1, 2, 3});
        verificar("Bruno recebe o arquivo por callback", bruno.esperar("arquivo nota.txt 3 bytes"));
        verificar("linha \"arquivo recebido\" na conversa", bruno.esperar("mensagem Ana: arquivo recebido: nota.txt"));

        titulo("6) Quem estava offline vê as mensagens ao voltar");
        String tokenDavi = servico.login("Davi", cifrar(servico, "senha4"), davi);
        verificar("Davi vê a mensagem no histórico", servico.historicoPrivado(tokenDavi, "Ana").size() == 1);

        titulo("7) Grupo: pedido de entrada aceito e outro recusado");
        servico.criarGrupo(tokenAna, "Turma", RegraSucessao.MAIS_ANTIGO);
        esperarErro("nome de grupo repetido", () -> servico.criarGrupo(tokenBruno, "turma", RegraSucessao.ELIMINAR), "Já existe");
        servico.pedirEntrada(tokenBruno, "Turma");
        verificar("admin recebe o pedido por callback", ana.esperar("pedido Turma Bruno"));
        esperarErro("só o admin responde pedidos", () -> servico.responderPedido(tokenCarla, "Turma", "Bruno", true), "Só o admin");
        servico.responderPedido(tokenAna, "Turma", "Bruno", true);
        verificar("Bruno é avisado: aceito", bruno.esperar("Seu pedido para entrar em Turma foi aceito"));
        servico.pedirEntrada(tokenCarla, "Turma");
        servico.responderPedido(tokenAna, "Turma", "Carla", false);
        verificar("Carla é avisada: recusado", carla.esperar("Seu pedido para entrar em Turma foi recusado"));
        verificar("membros do grupo: Ana e Bruno", esperarGrupo(carla, "Turma", "admin=Ana membros=[Ana, Bruno] pedidos=[]"));

        titulo("8) Mensagem de grupo");
        servico.enviarGrupo(tokenAna, "Turma", "Bem-vindos!");
        verificar("Bruno recebe por callback", bruno.esperar("mensagem Ana: Bem-vindos!"));
        verificar("histórico do grupo no servidor", servico.historicoGrupo(tokenBruno, "Turma").size() == 1);
        esperarErro("quem não é membro não vê o histórico", () -> servico.historicoGrupo(tokenCarla, "Turma"), "não participa");

        titulo("9) Banir do grupo");
        entrarNoGrupo(servico, tokenAna, tokenCarla, "Turma", "Carla");
        servico.banirDoGrupo(tokenAna, "Turma", "Carla");
        verificar("Carla é avisada", carla.esperar("Você foi banido do grupo Turma"));
        verificar("Carla sai do grupo", esperarGrupo(ana, "Turma", "admin=Ana membros=[Ana, Bruno] pedidos=[]"));
        esperarErro("banida não pede entrada de novo", () -> servico.pedirEntrada(tokenCarla, "Turma"), "banido deste grupo");

        titulo("10) Admin sai: regra MAIS_ANTIGO");
        servico.criarGrupo(tokenAna, "Antigos", RegraSucessao.MAIS_ANTIGO);
        entrarNoGrupo(servico, tokenAna, tokenCarla, "Antigos", "Carla");
        entrarNoGrupo(servico, tokenAna, tokenBruno, "Antigos", "Bruno");
        servico.sairGrupo(tokenAna, "Antigos");
        verificar("Carla (a mais antiga) vira admin", esperarGrupo(bruno, "Antigos", "admin=Carla membros=[Carla, Bruno] pedidos=[]"));
        verificar("novo admin é avisado", carla.esperar("Você agora é o admin do grupo Antigos"));

        titulo("11) Admin sai: regra ALEATORIO");
        servico.criarGrupo(tokenAna, "Sorteio", RegraSucessao.ALEATORIO);
        entrarNoGrupo(servico, tokenAna, tokenBruno, "Sorteio", "Bruno");
        entrarNoGrupo(servico, tokenAna, tokenCarla, "Sorteio", "Carla");
        servico.sairGrupo(tokenAna, "Sorteio");
        boolean brunoSorteado = esperarGrupo(ana, "Sorteio", "admin=Bruno membros=[Bruno, Carla] pedidos=[]");
        boolean carlaSorteada = brunoSorteado || esperarGrupo(ana, "Sorteio", "admin=Carla membros=[Bruno, Carla] pedidos=[]");
        verificar("um dos membros é sorteado admin (" + (brunoSorteado ? "Bruno" : "Carla") + ")", brunoSorteado || carlaSorteada);

        titulo("12) Admin sai: regra ELIMINAR");
        servico.criarGrupo(tokenAna, "Temporario", RegraSucessao.ELIMINAR);
        entrarNoGrupo(servico, tokenAna, tokenBruno, "Temporario", "Bruno");
        servico.sairGrupo(tokenAna, "Temporario");
        verificar("membros são avisados", bruno.esperar("O grupo Temporario foi eliminado"));
        verificar("grupo some da lista", esperarGrupo(bruno, "Temporario", "inexistente"));

        titulo("13) Banimento da aplicação");
        servico.pedirBanimento(tokenAna, "Bruno", "teste de recusa");
        servidor.responderBanimento(esperarPedido(tela), false);
        verificar("pedido recusado: quem pediu é avisado", ana.esperar("Seu pedido de banimento de Bruno foi recusado"));
        servico.pedirBanimento(tokenBruno, "Carla", "spam");
        servidor.responderBanimento(esperarPedido(tela), true);
        verificar("banida é avisada por callback", carla.esperar("banido spam"));
        verificar("quem pediu é avisado", bruno.esperar("Seu pedido de banimento de Carla foi aceito"));
        esperarErro("banida não consegue entrar", () -> servico.login("Carla", cifrar(servico, "senha3"), carla), "banido");
        esperarErro("token antigo da banida deixa de valer", () -> servico.enviarPrivado(tokenCarla, "Ana", "oi"), "Sessão inválida");
        verificar("sai de Antigos (era admin: Bruno assume)", esperarGrupo(ana, "Antigos", "admin=Bruno membros=[Bruno] pedidos=[]"));
        verificar("sai de Sorteio", esperarGrupo(ana, "Sorteio", "admin=Bruno membros=[Bruno] pedidos=[]"));
        verificar("some da lista de usuários dos clientes", ana.esperar("usuarios [Ana, Bruno, Davi]"));

        titulo("14) Parar o servidor");
        tela.pararServidor();
        verificar("Ana é avisada", ana.esperar("encerrando"));
        verificar("Bruno é avisado", bruno.esperar("encerrando"));
        verificar("Davi é avisado", davi.esperar("encerrando"));

        System.out.println();
        System.out.println(falhas == 0 ? "RESULTADO: TUDO OK" : "RESULTADO: " + falhas + " FALHA(S)");
        System.exit(falhas == 0 ? 0 : 1);
    }

    // Mostra-se o título de uma parte do teste.
    private static void titulo(String texto) {
        System.out.println();
        System.out.println(texto);
    }

    // Confere-se uma condição e mostra-se OK ou FALHOU.
    private static void verificar(String descricao, boolean condicao) {
        System.out.println((condicao ? "   OK      " : "   FALHOU  ") + descricao);
        if (!condicao) {
            falhas++;
        }
    }

    // Confere-se que a chamada é recusada com uma ChatException que contém o trecho esperado.
    private static void esperarErro(String descricao, TelaPrincipal.ChamadaRemota chamada, String trecho)
            throws RemoteException {
        try {
            chamada.executar();
            verificar(descricao + " (deveria ter sido recusado)", false);
        } catch (ChatException erro) {
            verificar(descricao + "  →  \"" + erro.getMessage() + "\"", erro.getMessage().contains(trecho));
        }
    }

    // Cifra-se a senha do mesmo jeito que a tela de login faz.
    private static byte[] cifrar(ServicoChat servico, String senha) throws RemoteException, ChatException {
        return Criptografia.cifrar(senha, servico.obterChavePublica());
    }

    // Cadastra-se o usuário e faz-se o login com o callback de teste.
    private static String cadastrarEEntrar(ServicoChat servico, String nome, String senha, ClienteDeTeste cliente)
            throws RemoteException, ChatException {
        servico.cadastrar(nome, cifrar(servico, senha));
        return servico.login(nome, cifrar(servico, senha), cliente);
    }

    // O membro pede entrada e o admin aceita.
    private static void entrarNoGrupo(ServicoChat servico, String tokenAdmin, String tokenMembro, String nomeGrupo,
                                      String nomeMembro) throws RemoteException, ChatException {
        servico.pedirEntrada(tokenMembro, nomeGrupo);
        servico.responderPedido(tokenAdmin, nomeGrupo, nomeMembro, true);
    }

    // Espera-se (até 3 s) que o cliente veja o grupo no estado descrito ("inexistente" se o grupo sumiu).
    private static boolean esperarGrupo(ClienteDeTeste cliente, String nomeGrupo, String estadoEsperado)
            throws InterruptedException {
        long limite = System.currentTimeMillis() + 3000;
        while (System.currentTimeMillis() < limite) {
            if (descreverGrupo(cliente.ultimosGrupos, nomeGrupo).equals(estadoEsperado)) {
                return true;
            }
            Thread.sleep(100);
        }
        return false;
    }

    // Descreve-se o grupo em uma linha: admin, membros e pedidos.
    private static String descreverGrupo(List<GrupoInfo> grupos, String nomeGrupo) {
        for (GrupoInfo grupo : grupos) {
            if (grupo.getNome().equals(nomeGrupo)) {
                return "admin=" + grupo.getNomeAdmin() + " membros=" + grupo.getMembros()
                        + " pedidos=" + grupo.getPedidosPendentes();
            }
        }
        return "inexistente";
    }

    // Espera-se (até 3 s) o pedido de banimento aparecer na tela do servidor.
    private static PedidoBanimento esperarPedido(TelaDeTeste tela) throws InterruptedException {
        long limite = System.currentTimeMillis() + 3000;
        while (System.currentTimeMillis() < limite) {
            List<PedidoBanimento> pedidos = tela.ultimosPedidos;
            if (!pedidos.isEmpty()) {
                return pedidos.get(0);
            }
            Thread.sleep(100);
        }
        throw new IllegalStateException("O pedido de banimento não chegou à tela do servidor.");
    }
}
