package servidor;

import java.awt.*;
import java.awt.event.*;
import java.rmi.RemoteException;
import java.rmi.registry.Registry;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import javax.swing.*;

import comum.Visual;
import comunicacao.ConexaoRmi;

// Tela do servidor: configuração (IP, porta, limite de arquivo), Iniciar/Parar, usuários, log e pedidos de banimento.
public class TelaServidor extends JFrame {

    private static final DateTimeFormatter FORMATO_HORA = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final JTextField campoIp = new JTextField();
    private final JTextField campoPorta = new JTextField(String.valueOf(ConexaoRmi.PORTA_PADRAO));
    private final SpinnerNumberModel modeloLimiteMb = new SpinnerNumberModel(5, 1, 100, 1);
    private final JButton botaoIniciar = Visual.botaoPrincipal("Iniciar");
    private final JButton botaoParar = new JButton("Parar");
    private final JLabel rotuloEstado = new JLabel();
    private final DefaultListModel<String> modeloUsuarios = new DefaultListModel<>();
    private final DefaultListModel<PedidoBanimento> modeloPedidos = new DefaultListModel<>();
    private final JList<PedidoBanimento> listaPedidos = new JList<>(modeloPedidos);
    private final JTextArea areaLog = new JTextArea();
    private ServicoChatImpl servico;
    private Registry registry;

    // Monta-se a janela do servidor.
    public TelaServidor() {
        super("WhatsUT · Servidor");
        JPanel cabecalho = Visual.cabecalho("WhatsUT · Servidor");
        rotuloEstado.setForeground(Color.WHITE);
        cabecalho.add(rotuloEstado, BorderLayout.EAST);
        JPanel conteudo = new JPanel(new BorderLayout(Visual.MARGEM, Visual.MARGEM));
        conteudo.setBorder(Visual.margem());
        conteudo.add(montarColunaEsquerda(), BorderLayout.WEST);
        conteudo.add(montarColunaDireita(), BorderLayout.CENTER);
        add(cabecalho, BorderLayout.NORTH);
        add(conteudo, BorderLayout.CENTER);
        configurarEventos();
        mostrarEstado(false);
        setSize(1050, 650);
        setLocationRelativeTo(null);
    }

    // Monta-se a coluna da esquerda: configuração em cima e usuários embaixo.
    private JPanel montarColunaEsquerda() {
        JPanel formulario = new JPanel(new GridLayout(0, 2, 8, 8));
        formulario.add(new JLabel("IP do servidor"));
        formulario.add(campoIp);
        formulario.add(new JLabel("Porta"));
        formulario.add(campoPorta);
        formulario.add(new JLabel("Limite de arquivo (MB)"));
        formulario.add(new JSpinner(modeloLimiteMb));
        JPanel botoes = new JPanel(new GridLayout(1, 2, 8, 0));
        botoes.add(botaoParar);
        botoes.add(botaoIniciar);
        JPanel coluna = new JPanel(new BorderLayout(0, Visual.MARGEM));
        coluna.add(Visual.secao("Configuração", formulario, botoes), BorderLayout.NORTH);
        coluna.add(Visual.secao("Usuários", new JScrollPane(new JList<>(modeloUsuarios)), null), BorderLayout.CENTER);
        coluna.setPreferredSize(new Dimension(340, 0));
        return coluna;
    }

    // Monta-se a coluna da direita: log de eventos em cima e pedidos de banimento embaixo.
    private JPanel montarColunaDireita() {
        areaLog.setEditable(false);
        areaLog.setLineWrap(true);
        areaLog.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        JButton botaoAceitar = Visual.botaoPrincipal("Aceitar (banir)");
        JButton botaoRecusar = new JButton("Recusar");
        botaoAceitar.addActionListener(evento -> responderPedidoSelecionado(true));
        botaoRecusar.addActionListener(evento -> responderPedidoSelecionado(false));
        JPanel botoes = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        botoes.add(botaoRecusar);
        botoes.add(botaoAceitar);
        JPanel coluna = new JPanel(new GridLayout(2, 1, 0, Visual.MARGEM));
        coluna.add(Visual.secao("Log de eventos", new JScrollPane(areaLog), null));
        coluna.add(Visual.secao("Pedidos de banimento", new JScrollPane(listaPedidos), botoes));
        return coluna;
    }

    // Ligam-se os botões, o limite de arquivo e o fechamento da janela às suas ações.
    private void configurarEventos() {
        botaoIniciar.addActionListener(evento -> aoClicarIniciar());
        botaoParar.addActionListener(evento -> aoClicarParar());
        modeloLimiteMb.addChangeListener(evento -> aplicarLimite());
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            // Ao fechar a janela, para-se o servidor (avisando os clientes) e encerra-se o programa.
            @Override
            public void windowClosing(WindowEvent evento) {
                if (servico != null) {
                    aoClicarParar();
                }
                System.exit(0);
            }
        });
    }

    // Lê-se a configuração da tela e inicia-se o servidor.
    private void aoClicarIniciar() {
        try {
            int porta = Integer.parseInt(campoPorta.getText().trim());
            iniciarServidor(campoIp.getText().trim(), porta);
            aplicarLimite();
            mostrarEstado(true);
            registrarLog("Servidor iniciado na porta " + porta + ".");
        } catch (NumberFormatException erro) {
            mostrarErro("A porta precisa ser um número.");
        } catch (RemoteException erro) {
            mostrarErro("Não foi possível iniciar o servidor: " + erro.getMessage());
        }
    }

    // Anuncia-se o IP, cria-se o serviço (o super() o exporta) e publica-se no registro RMI pelo nome "WhatsUT".
    public ServicoChatImpl iniciarServidor(String ip, int porta) throws RemoteException {
        ConexaoRmi.anunciarEndereco(ip);
        ServicoChatImpl novoServico = new ServicoChatImpl(this);
        try {
            registry = ConexaoRmi.publicar(porta, novoServico);
        } catch (RemoteException erro) {
            // A porta não abriu: o serviço sai do ar, porque nenhum cliente vai achá-lo.
            ConexaoRmi.tirarDoAr(novoServico);
            throw erro;
        }
        servico = novoServico;
        return servico;
    }

    // Para-se o servidor pela tela e limpam-se as listas (os dados ficavam só em memória).
    private void aoClicarParar() {
        pararServidor();
        modeloUsuarios.clear();
        modeloPedidos.clear();
        mostrarEstado(false);
        registrarLog("Servidor parado.");
    }

    // Avisam-se os clientes e tiram-se do ar o serviço e o registro RMI.
    public void pararServidor() {
        servico.encerrar();
        ConexaoRmi.tirarDoAr(servico);
        ConexaoRmi.tirarDoAr(registry);
        servico = null;
        registry = null;
    }

    // O limite escolhido na tela passa a valer na hora, mesmo com o servidor rodando.
    private void aplicarLimite() {
        if (servico != null) {
            servico.definirLimiteArquivo(modeloLimiteMb.getNumber().longValue() * 1024 * 1024);
        }
    }

    // O operador aceita ou recusa o pedido de banimento selecionado.
    private void responderPedidoSelecionado(boolean aceitar) {
        PedidoBanimento pedido = listaPedidos.getSelectedValue();
        if (pedido == null || servico == null) {
            mostrarErro("Selecione um pedido.");
            return;
        }
        servico.responderBanimento(pedido, aceitar);
    }

    // Mostra-se no topo se o servidor está rodando e liberam-se só os campos que podem mudar.
    private void mostrarEstado(boolean rodando) {
        rotuloEstado.setText(rodando ? "● Rodando" : "● Parado");
        campoIp.setEnabled(!rodando);
        campoPorta.setEnabled(!rodando);
        botaoIniciar.setEnabled(!rodando);
        botaoParar.setEnabled(rodando);
    }

    // Acrescenta-se uma linha com a hora ao log (pode ser chamado de qualquer thread).
    public void registrarLog(String texto) {
        String linha = "[" + LocalTime.now().format(FORMATO_HORA) + "] " + texto + "\n";
        SwingUtilities.invokeLater(() -> {
            areaLog.append(linha);
            areaLog.setCaretPosition(areaLog.getDocument().getLength());
        });
    }

    // Troca-se a lista de usuários mostrada (online, offline ou banido).
    public void atualizarUsuarios(List<String> linhas) {
        SwingUtilities.invokeLater(() -> {
            modeloUsuarios.clear();
            modeloUsuarios.addAll(linhas);
        });
    }

    // Troca-se a lista de pedidos de banimento à espera do operador.
    public void atualizarPedidos(List<PedidoBanimento> pedidos) {
        SwingUtilities.invokeLater(() -> {
            modeloPedidos.clear();
            modeloPedidos.addAll(pedidos);
        });
    }

    // Mostra-se uma mensagem de erro ao operador.
    private void mostrarErro(String texto) {
        JOptionPane.showMessageDialog(this, texto, "WhatsUT", JOptionPane.WARNING_MESSAGE);
    }

    // Abre-se a tela do servidor com o visual do WhatsUT.
    public static void main(String[] argumentos) {
        Visual.aplicar();
        SwingUtilities.invokeLater(() -> new TelaServidor().setVisible(true));
    }
}
