package cliente;

import java.awt.*;
import java.awt.event.*;
import java.io.IOException;
import java.nio.file.*;
import java.rmi.RemoteException;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;

import comum.*;
import comunicacao.*;

// Janela principal do cliente: usuários e grupos à esquerda, conversa à direita; recebe os avisos do callback.
public class TelaPrincipal extends JFrame {

    // Uma chamada ao servidor, que pode falhar na rede (RemoteException) ou ser recusada por ele (ChatException).
    public interface ChamadaRemota {
        void executar() throws RemoteException, ChatException;
    }

    private final String meuNome;
    private final DefaultListModel<UsuarioInfo> modeloUsuarios = new DefaultListModel<>();
    private final JList<UsuarioInfo> listaUsuarios = new JList<>(modeloUsuarios);
    private final DefaultListModel<GrupoInfo> modeloGrupos = new DefaultListModel<>();
    private final JList<GrupoInfo> listaGrupos = new JList<>(modeloGrupos);
    private final DefaultListModel<Mensagem> modeloMensagens = new DefaultListModel<>();
    private final JList<Mensagem> listaMensagens = new JList<>(modeloMensagens);
    // Um único desenhista de linhas, reaproveitado pelas três listas.
    private final DefaultListCellRenderer desenhista = new DefaultListCellRenderer();
    private final JLabel rotuloConversa = new JLabel();
    private final JTextField campoMensagem = new JTextField();
    private final JButton botaoEnviar = Visual.botaoPrincipal("Enviar");
    private final JButton botaoArquivo = new JButton("Enviar arquivo");
    private ServicoChat servico;
    private String token;
    private ClienteCallback callback;
    // Conversa mostrada à direita: nome do outro usuário ou do grupo (null quando nenhuma está aberta).
    private String conversaAberta;
    private boolean conversaDeGrupo;
    // Grupo escolhido na lista (mesmo que o usuário não participe dele), usado pelas ações de grupo.
    private String grupoEscolhido;

    // Monta-se a janela; ela só aparece depois que o login der certo.
    public TelaPrincipal(String meuNome) {
        super("WhatsUT · " + meuNome);
        this.meuNome = meuNome;
        JPanel cabecalho = Visual.cabecalho("WhatsUT · " + meuNome);
        cabecalho.add(criarBotao("Sair", () -> sair(false)), BorderLayout.EAST);
        JPanel conteudo = new JPanel(new BorderLayout(Visual.MARGEM, Visual.MARGEM));
        conteudo.setBorder(Visual.margem());
        conteudo.add(montarColunaEsquerda(), BorderLayout.WEST);
        conteudo.add(montarConversa(), BorderLayout.CENTER);
        add(cabecalho, BorderLayout.NORTH);
        add(conteudo, BorderLayout.CENTER);
        configurarListas();
        configurarFechamento();
        fecharConversa("Escolha um usuário ou um grupo para conversar.");
        setSize(1150, 700);
        setLocationRelativeTo(null);
    }

    // Guarda-se a conexão com o servidor criada no login.
    public void iniciar(ServicoChat servico, String token, ClienteCallback callback) {
        this.servico = servico;
        this.token = token;
        this.callback = callback;
    }

    // Monta-se a coluna da esquerda: usuários em cima e grupos embaixo.
    private JPanel montarColunaEsquerda() {
        JPanel botoesGrupo = new JPanel(new GridLayout(0, 2, 6, 6));
        botoesGrupo.add(criarBotao("Criar grupo", this::criarGrupo));
        botoesGrupo.add(criarBotao("Pedir entrada", this::pedirEntrada));
        botoesGrupo.add(criarBotao("Responder pedidos", this::responderPedidos));
        botoesGrupo.add(criarBotao("Banir do grupo", this::banirDoGrupo));
        botoesGrupo.add(criarBotao("Sair do grupo", this::sairDoGrupo));
        JButton botaoBanimento = criarBotao("Pedir banimento de um usuário", this::pedirBanimento);
        JPanel coluna = new JPanel(new GridLayout(2, 1, 0, Visual.MARGEM));
        coluna.add(Visual.secao("Usuários", new JScrollPane(listaUsuarios), botaoBanimento));
        coluna.add(Visual.secao("Grupos", new JScrollPane(listaGrupos), botoesGrupo));
        coluna.setPreferredSize(new Dimension(380, 0));
        return coluna;
    }

    // Monta-se a área de conversa: título, mensagens e o campo de envio.
    private JPanel montarConversa() {
        rotuloConversa.setFont(Visual.FONTE.deriveFont(Font.BOLD, 18f));
        campoMensagem.addActionListener(evento -> enviarMensagem());
        botaoEnviar.addActionListener(evento -> enviarMensagem());
        botaoArquivo.addActionListener(evento -> enviarArquivo());
        JPanel botoes = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        botoes.add(botaoArquivo);
        botoes.add(botaoEnviar);
        JPanel rodape = new JPanel(new BorderLayout(6, 0));
        rodape.add(campoMensagem, BorderLayout.CENTER);
        rodape.add(botoes, BorderLayout.EAST);
        JPanel conversa = new JPanel(new BorderLayout(0, 8));
        conversa.add(rotuloConversa, BorderLayout.NORTH);
        conversa.add(new JScrollPane(listaMensagens), BorderLayout.CENTER);
        conversa.add(rodape, BorderLayout.SOUTH);
        return conversa;
    }

    // Liga-se cada lista ao seu desenho e ao que acontece quando um item é escolhido.
    private void configurarListas() {
        listaUsuarios.setCellRenderer((lista, usuario, indice, selecionado, comFoco) ->
                desenharUsuario(lista, usuario, indice, selecionado));
        listaGrupos.setCellRenderer((lista, grupo, indice, selecionado, comFoco) ->
                desenharGrupo(lista, grupo, indice, selecionado));
        listaMensagens.setCellRenderer((lista, mensagem, indice, selecionado, comFoco) ->
                desenharMensagem(lista, mensagem, indice, selecionado));
        listaUsuarios.addListSelectionListener(evento -> aoEscolherUsuario());
        listaGrupos.addListSelectionListener(evento -> aoEscolherGrupo());
    }

    // Ao fechar a janela, faz-se o logout antes de encerrar o programa.
    private void configurarFechamento() {
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            // Chamado quando o usuário clica no X da janela.
            @Override
            public void windowClosing(WindowEvent evento) {
                sair(true);
            }
        });
    }

    // Cria-se um botão que executa a ação indicada ao ser clicado.
    private static JButton criarBotao(String texto, Runnable acao) {
        JButton botao = new JButton(texto);
        botao.addActionListener(evento -> acao.run());
        return botao;
    }

    // Prepara-se o desenhista com o texto e as cores padrão da lista (seleção, fonte e margem).
    private void prepararLinha(JList<?> lista, String texto, int indice, boolean selecionado) {
        desenhista.getListCellRendererComponent(lista, texto, indice, selecionado, false);
        desenhista.setHorizontalAlignment(SwingConstants.LEFT);
        desenhista.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
    }

    // Desenha-se o usuário: verde se online, cinza se offline, e em negrito quem está nesta janela.
    private Component desenharUsuario(JList<?> lista, UsuarioInfo usuario, int indice, boolean selecionado) {
        String situacao = usuario.isOnline() ? "online" : "offline";
        String texto = "● " + usuario.getNome() + "  ·  " + situacao + (souEu(usuario.getNome()) ? "  (você)" : "");
        prepararLinha(lista, texto, indice, selecionado);
        if (!selecionado) {
            desenhista.setForeground(usuario.isOnline() ? Visual.COR_ONLINE : Visual.COR_OFFLINE);
        }
        if (souEu(usuario.getNome())) {
            desenhista.setFont(desenhista.getFont().deriveFont(Font.BOLD));
        }
        return desenhista;
    }

    // Desenha-se o grupo com a situação de quem está olhando.
    private Component desenharGrupo(JList<?> lista, GrupoInfo grupo, int indice, boolean selecionado) {
        prepararLinha(lista, grupo.getNome() + "  ·  " + situacaoNoGrupo(grupo), indice, selecionado);
        return desenhista;
    }

    // Desenha-se a mensagem com hora e nome: as minhas à direita com fundo colorido, as dos outros à esquerda.
    private Component desenharMensagem(JList<?> lista, Mensagem mensagem, int indice, boolean selecionado) {
        String texto = "[" + mensagem.getHora() + "]  " + mensagem.getRemetente() + ":  " + mensagem.getTexto();
        prepararLinha(lista, texto, indice, selecionado);
        if (!souEu(mensagem.getRemetente())) {
            return desenhista;
        }
        desenhista.setHorizontalAlignment(SwingConstants.RIGHT);
        if (!selecionado) {
            desenhista.setBackground(Visual.COR_MINHA_MENSAGEM);
        }
        return desenhista;
    }

    // Descreve-se a relação do usuário com o grupo: admin (com os pedidos), membro, pedido pendente ou não membro.
    private String situacaoNoGrupo(GrupoInfo grupo) {
        int pendentes = grupo.getPedidosPendentes().size();
        if (souEu(grupo.getNomeAdmin())) {
            return pendentes == 0 ? "você é o admin" : "você é o admin  ·  " + pendentes + " pedido(s)";
        }
        String admin = "admin: " + grupo.getNomeAdmin() + "  ·  ";
        if (estouNaLista(grupo.getMembros())) {
            return admin + "membro";
        }
        return admin + (estouNaLista(grupo.getPedidosPendentes()) ? "pedido pendente" : "não membro");
    }

    // Abre-se a conversa privada com o usuário escolhido na lista.
    private void aoEscolherUsuario() {
        UsuarioInfo usuario = listaUsuarios.getSelectedValue();
        if (usuario == null || souEu(usuario.getNome())) {
            return;
        }
        if (!conversaDeGrupo && usuario.getNome().equals(conversaAberta)) {
            return;
        }
        grupoEscolhido = null;
        listaGrupos.clearSelection();
        abrirConversa(usuario.getNome(), false);
    }

    // Guarda-se o grupo escolhido na lista e mostra-se a conversa dele.
    private void aoEscolherGrupo() {
        GrupoInfo grupo = listaGrupos.getSelectedValue();
        if (grupo == null || grupo.getNome().equals(grupoEscolhido)) {
            return;
        }
        grupoEscolhido = grupo.getNome();
        listaUsuarios.clearSelection();
        mostrarGrupo(grupo);
    }

    // Mostra-se o grupo: o histórico, se o usuário é membro; senão, a dica para pedir entrada.
    private void mostrarGrupo(GrupoInfo grupo) {
        if (!estouNaLista(grupo.getMembros())) {
            fecharConversa(grupo.getNome() + ": você não participa (use \"Pedir entrada\").");
            return;
        }
        if (!conversaDeGrupo || !grupo.getNome().equals(conversaAberta)) {
            abrirConversa(grupo.getNome(), true);
        }
    }

    // Busca-se no servidor o histórico (do grupo ou do privado) e mostra-se a conversa.
    private void abrirConversa(String nome, boolean deGrupo) {
        executarNoServidor(this, () -> {
            List<Mensagem> historico = deGrupo
                    ? servico.historicoGrupo(token, nome) : servico.historicoPrivado(token, nome);
            SwingUtilities.invokeLater(() -> mostrarConversa(nome, deGrupo, historico));
        });
    }

    // Mostra-se a conversa com o histórico e libera-se o envio (arquivo só no chat privado).
    private void mostrarConversa(String nome, boolean deGrupo, List<Mensagem> historico) {
        conversaAberta = nome;
        conversaDeGrupo = deGrupo;
        rotuloConversa.setText(deGrupo ? "Grupo " + nome : "Conversa com " + nome);
        modeloMensagens.clear();
        modeloMensagens.addAll(historico);
        rolarParaOFim();
        habilitarEnvio(true, !deGrupo);
        campoMensagem.requestFocusInWindow();
    }

    // Fecha-se a conversa e mostra-se só um texto no lugar do título.
    private void fecharConversa(String texto) {
        conversaAberta = null;
        conversaDeGrupo = false;
        rotuloConversa.setText(texto);
        modeloMensagens.clear();
        habilitarEnvio(false, false);
    }

    // Liga-se ou desliga-se o campo de mensagem e os botões de envio.
    private void habilitarEnvio(boolean mensagem, boolean arquivo) {
        campoMensagem.setEnabled(mensagem);
        botaoEnviar.setEnabled(mensagem);
        botaoArquivo.setEnabled(arquivo);
    }

    // Rola-se a lista de mensagens até a última.
    private void rolarParaOFim() {
        if (!modeloMensagens.isEmpty()) {
            listaMensagens.ensureIndexIsVisible(modeloMensagens.size() - 1);
        }
    }

    // Envia-se o texto digitado para a conversa aberta; ele aparece quando o servidor o devolve pelo callback.
    private void enviarMensagem() {
        String texto = campoMensagem.getText();
        String destino = conversaAberta;
        boolean deGrupo = conversaDeGrupo;
        if (destino == null || texto.isBlank()) {
            return;
        }
        campoMensagem.setText("");
        executarNoServidor(this, () -> {
            if (deGrupo) {
                servico.enviarGrupo(token, destino, texto);
            } else {
                servico.enviarPrivado(token, destino, texto);
            }
        });
    }

    // Escolhe-se um arquivo do disco e envia-se ao outro usuário da conversa privada.
    private void enviarArquivo() {
        JFileChooser seletor = new JFileChooser();
        if (conversaAberta == null || seletor.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        Path caminho = seletor.getSelectedFile().toPath();
        String destino = conversaAberta;
        try {
            byte[] conteudo = Files.readAllBytes(caminho);
            String nomeArquivo = caminho.getFileName().toString();
            executarNoServidor(this, () -> servico.enviarArquivo(token, destino, nomeArquivo, conteudo));
        } catch (IOException erro) {
            mostrarAviso("Não foi possível ler o arquivo.");
        }
    }

    // Pede-se o nome e a regra de sucessão e cria-se o grupo no servidor.
    private void criarGrupo() {
        JTextField campoNomeGrupo = new JTextField();
        JComboBox<RegraSucessao> caixaRegra = new JComboBox<>(RegraSucessao.values());
        Object[] campos = {"Nome do grupo:", campoNomeGrupo, "Quando o admin sair do grupo:", caixaRegra};
        int resposta = JOptionPane.showConfirmDialog(this, campos, "Criar grupo", JOptionPane.OK_CANCEL_OPTION);
        if (resposta != JOptionPane.OK_OPTION) {
            return;
        }
        String nomeGrupo = campoNomeGrupo.getText();
        RegraSucessao regra = caixaRegra.getItemAt(caixaRegra.getSelectedIndex());
        executarNoServidor(this, () -> servico.criarGrupo(token, nomeGrupo, regra));
    }

    // Pede-se para entrar no grupo escolhido; o admin decide.
    private void pedirEntrada() {
        GrupoInfo grupo = grupoSelecionado();
        if (grupo == null) {
            return;
        }
        executarNoServidor(this, () -> {
            servico.pedirEntrada(token, grupo.getNome());
            avisarDepois("Pedido enviado ao admin do grupo " + grupo.getNome() + ".");
        });
    }

    // O admin escolhe um pedido pendente do grupo escolhido e responde.
    private void responderPedidos() {
        GrupoInfo grupo = grupoSelecionado();
        if (grupo == null) {
            return;
        }
        String solicitante = escolherNome("Pedidos para entrar em " + grupo.getNome() + ":", grupo.getPedidosPendentes());
        if (solicitante != null) {
            perguntarPedidoEntrada(grupo.getNome(), solicitante);
        }
    }

    // Pergunta-se ao admin se aceita o pedido de entrada (chamado também pelo callback, na hora do pedido).
    public void perguntarPedidoEntrada(String nomeGrupo, String solicitante) {
        String[] opcoes = {"Aceitar", "Recusar", "Depois"};
        int escolha = JOptionPane.showOptionDialog(this, solicitante + " quer entrar no grupo " + nomeGrupo + ".",
                "Pedido de entrada", JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE, null, opcoes, opcoes[0]);
        if (escolha == 0 || escolha == 1) {
            boolean aceitar = escolha == 0;
            executarNoServidor(this, () -> servico.responderPedido(token, nomeGrupo, solicitante, aceitar));
        }
    }

    // O admin escolhe um membro e o bane do grupo.
    private void banirDoGrupo() {
        GrupoInfo grupo = grupoSelecionado();
        if (grupo == null) {
            return;
        }
        String membro = escolherNome("Banir quem do grupo " + grupo.getNome() + "?", semMeuNome(grupo.getMembros()));
        if (membro != null) {
            executarNoServidor(this, () -> servico.banirDoGrupo(token, grupo.getNome(), membro));
        }
    }

    // Sai-se do grupo escolhido, depois de confirmar.
    private void sairDoGrupo() {
        GrupoInfo grupo = grupoSelecionado();
        if (grupo == null) {
            return;
        }
        int resposta = JOptionPane.showConfirmDialog(this, "Sair do grupo " + grupo.getNome() + "?", "Sair do grupo",
                JOptionPane.YES_NO_OPTION);
        if (resposta == JOptionPane.YES_OPTION) {
            executarNoServidor(this, () -> servico.sairGrupo(token, grupo.getNome()));
        }
    }

    // Escolhe-se um usuário e um motivo, e pede-se ao servidor o banimento dele da aplicação.
    private void pedirBanimento() {
        List<String> nomes = new ArrayList<>();
        for (int indice = 0; indice < modeloUsuarios.size(); indice++) {
            nomes.add(modeloUsuarios.get(indice).getNome());
        }
        String alvo = escolherNome("Pedir o banimento de quem?", semMeuNome(nomes));
        if (alvo == null) {
            return;
        }
        String motivo = JOptionPane.showInputDialog(this, "Motivo do pedido de banimento de " + alvo + ":");
        if (motivo == null) {
            return;
        }
        executarNoServidor(this, () -> {
            servico.pedirBanimento(token, alvo, motivo);
            avisarDepois("Pedido enviado ao operador do servidor.");
        });
    }

    // Devolve-se o grupo escolhido na lista (com os dados mais novos), ou avisa-se que nenhum foi escolhido.
    private GrupoInfo grupoSelecionado() {
        GrupoInfo grupo = buscarGrupoNaLista(grupoEscolhido);
        if (grupo == null) {
            mostrarAviso("Escolha um grupo na lista.");
        }
        return grupo;
    }

    // Mostra-se uma caixa de escolha com os nomes; devolve-se o escolhido, ou null se não houver ou se cancelar.
    private String escolherNome(String pergunta, List<String> nomes) {
        if (nomes.isEmpty()) {
            mostrarAviso("Não há ninguém para escolher.");
            return null;
        }
        JComboBox<String> caixa = new JComboBox<>();
        for (String nome : nomes) {
            caixa.addItem(nome);
        }
        Object[] campos = {pergunta, caixa};
        int resposta = JOptionPane.showConfirmDialog(this, campos, "WhatsUT", JOptionPane.OK_CANCEL_OPTION);
        return resposta == JOptionPane.OK_OPTION ? caixa.getItemAt(caixa.getSelectedIndex()) : null;
    }

    // Mostra-se a mensagem recebida, se ela for da conversa que está aberta.
    public void mostrarMensagemRecebida(Mensagem mensagem) {
        if (pertenceAConversaAberta(mensagem)) {
            modeloMensagens.addElement(mensagem);
            rolarParaOFim();
        }
    }

    // Salva-se o arquivo recebido na pasta "recebidos", ao lado do programa.
    public void salvarArquivoRecebido(String remetente, String nomeArquivo, byte[] conteudo) {
        try {
            Path pasta = Files.createDirectories(Paths.get("recebidos"));
            // getFileName() descarta pastas do nome, para o arquivo não ser gravado fora de "recebidos".
            Files.write(pasta.resolve(Paths.get(nomeArquivo).getFileName()), conteudo);
        } catch (IOException erro) {
            mostrarAviso("Não foi possível salvar o arquivo enviado por " + remetente + ".");
        }
    }

    // Troca-se a lista de usuários pela que o servidor enviou.
    public void atualizarUsuarios(List<UsuarioInfo> usuarios) {
        modeloUsuarios.clear();
        modeloUsuarios.addAll(usuarios);
    }

    // Troca-se a lista de grupos e volta-se a marcar o grupo que estava escolhido.
    public void atualizarGrupos(List<GrupoInfo> grupos) {
        modeloGrupos.clear();
        modeloGrupos.addAll(grupos);
        if (grupoEscolhido == null) {
            return;
        }
        GrupoInfo grupo = buscarGrupoNaLista(grupoEscolhido);
        if (grupo == null) {
            grupoEscolhido = null;
            fecharConversa("O grupo não existe mais.");
            return;
        }
        listaGrupos.setSelectedValue(grupo, false);
        mostrarGrupo(grupo);
    }

    // Mostra-se um aviso ao usuário.
    public void mostrarAviso(String texto) {
        JOptionPane.showMessageDialog(this, texto, "WhatsUT", JOptionPane.INFORMATION_MESSAGE);
    }

    // Mostra-se o aviso (banimento ou servidor parado), tira-se o callback do ar e volta-se à tela de login.
    public void voltarAoLogin(String texto) {
        mostrarAviso(texto);
        ConexaoRmi.tirarDoAr(callback);
        abrirLogin();
    }

    // Faz-se o logout em outra thread, tira-se o callback do ar e volta-se ao login (ou fecha-se o programa).
    private void sair(boolean fecharPrograma) {
        executarNoServidor(this, () -> {
            try {
                servico.logout(token);
            } finally {
                // O servidor não consegue mais chamar este cliente.
                ConexaoRmi.tirarDoAr(callback);
                SwingUtilities.invokeLater(() -> concluirSaida(fecharPrograma));
            }
        });
    }

    // Termina-se a saída: fecha-se o programa ou volta-se à tela de login.
    private void concluirSaida(boolean fecharPrograma) {
        if (fecharPrograma) {
            System.exit(0);
        }
        abrirLogin();
    }

    // Fecha-se esta janela e abre-se a tela de login.
    private void abrirLogin() {
        dispose();
        new TelaLogin().setVisible(true);
    }

    // Executa-se a chamada ao servidor em outra thread, para a janela não travar esperando a rede, e mostra-se o erro se houver.
    public static void executarNoServidor(Component janela, ChamadaRemota chamada) {
        new Thread(() -> {
            try {
                chamada.executar();
            } catch (ChatException erro) {
                mostrarErro(janela, erro.getMessage());
            } catch (RemoteException erro) {
                mostrarErro(janela, "Sem comunicação com o servidor.");
            }
        }).start();
    }

    // Mostra-se a mensagem de erro na thread do Swing.
    private static void mostrarErro(Component janela, String texto) {
        SwingUtilities.invokeLater(() ->
                JOptionPane.showMessageDialog(janela, texto, "WhatsUT", JOptionPane.WARNING_MESSAGE));
    }

    // Mostra-se um aviso a partir de outra thread (depois que o servidor confirmou algo).
    private void avisarDepois(String texto) {
        SwingUtilities.invokeLater(() -> mostrarAviso(texto));
    }

    // Confere-se se a mensagem é da conversa aberta: o grupo, ou o outro participante do privado.
    private boolean pertenceAConversaAberta(Mensagem mensagem) {
        if (conversaAberta == null || mensagem.isDeGrupo() != conversaDeGrupo) {
            return false;
        }
        if (conversaDeGrupo) {
            return conversaAberta.equals(mensagem.getDestino());
        }
        String outroUsuario = souEu(mensagem.getRemetente()) ? mensagem.getDestino() : mensagem.getRemetente();
        return conversaAberta.equalsIgnoreCase(outroUsuario);
    }

    // Procura-se o grupo pelo nome na lista recebida do servidor.
    private GrupoInfo buscarGrupoNaLista(String nomeGrupo) {
        for (int indice = 0; indice < modeloGrupos.size(); indice++) {
            if (modeloGrupos.get(indice).getNome().equals(nomeGrupo)) {
                return modeloGrupos.get(indice);
            }
        }
        return null;
    }

    // Confere-se se o nome é o do usuário desta janela (o servidor não diferencia maiúsculas).
    private boolean souEu(String nome) {
        return meuNome.equalsIgnoreCase(nome);
    }

    // Confere-se se o usuário desta janela está na lista de nomes.
    private boolean estouNaLista(List<String> nomes) {
        for (String nome : nomes) {
            if (souEu(nome)) {
                return true;
            }
        }
        return false;
    }

    // Devolve-se uma cópia da lista sem o nome do usuário desta janela.
    private List<String> semMeuNome(List<String> nomes) {
        List<String> outros = new ArrayList<>();
        for (String nome : nomes) {
            if (!souEu(nome)) {
                outros.add(nome);
            }
        }
        return outros;
    }
}
