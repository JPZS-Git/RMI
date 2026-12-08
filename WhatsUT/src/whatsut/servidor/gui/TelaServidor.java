package whatsut.servidor.gui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.SwingUtilities;

import whatsut.Aparencia;
import whatsut.comum.dto.UsuarioInfo;
import whatsut.servidor.ConfiguracaoServidor;
import whatsut.servidor.eventos.OuvinteServidor;
import whatsut.servidor.modelo.PedidoBanimento;
import whatsut.servidor.rmi.ServidorRMI;

/** Janela do servidor: configuração e usuários à esquerda; log e pedidos em abas à direita. */
public final class TelaServidor extends JFrame implements OuvinteServidor {

    private static final int ABA_BANIMENTOS = 1;

    private final PainelConfiguracao painelConfiguracao;
    private final PainelUsuariosServidor painelUsuarios = new PainelUsuariosServidor();
    private final PainelLog painelLog = new PainelLog();
    private final PainelBanimentos painelBanimentos;
    private final JTabbedPane abas = new JTabbedPane();

    public TelaServidor() {
        super("WhatsUT — Servidor");
        ConfiguracaoServidor configuracao = new ConfiguracaoServidor();
        // A própria tela é o ouvinte: o servidor avisa a tela sem depender dela.
        ServidorRMI servidor = new ServidorRMI(configuracao, this);
        painelConfiguracao = new PainelConfiguracao(servidor, configuracao);
        painelBanimentos = new PainelBanimentos(servidor);
        montarLayout();

        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent evento) {
                painelConfiguracao.pararSeEstiverRodando();
                System.exit(0);
            }
        });
    }

    private void montarLayout() {
        JPanel colunaEsquerda = new JPanel(new BorderLayout(0, 12));
        colunaEsquerda.add(painelConfiguracao, BorderLayout.NORTH);
        colunaEsquerda.add(painelUsuarios, BorderLayout.CENTER);
        colunaEsquerda.setPreferredSize(new Dimension(330, 0));

        abas.addTab("Log", painelLog);
        abas.addTab("Pedidos de banimento", painelBanimentos);

        JLabel titulo = new JLabel("WhatsUT — Servidor");
        titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 20f));
        titulo.setForeground(Aparencia.COR_DESTAQUE);

        JPanel conteudo = new JPanel(new BorderLayout(12, 12));
        conteudo.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        conteudo.add(titulo, BorderLayout.NORTH);
        conteudo.add(colunaEsquerda, BorderLayout.WEST);
        conteudo.add(abas, BorderLayout.CENTER);
        setContentPane(conteudo);
        setSize(1050, 640);
        setLocationRelativeTo(null);
    }

    // ------------------------------------------------------------ OuvinteServidor
    // Estes métodos são chamados por threads do RMI; a tela só pode ser alterada na thread do Swing.

    @Override
    public void registrarLog(String texto) {
        SwingUtilities.invokeLater(() -> painelLog.adicionar(texto));
    }

    @Override
    public void usuariosAtualizados(List<UsuarioInfo> ativos, List<String> banidos) {
        SwingUtilities.invokeLater(() -> {
            painelUsuarios.atualizar(ativos, banidos);
            painelBanimentos.atualizarBanidos(banidos);
        });
    }

    @Override
    public void pedidosBanimentoAtualizados(List<PedidoBanimento> pedidos) {
        SwingUtilities.invokeLater(() -> {
            painelBanimentos.atualizarPedidos(pedidos);
            abas.setTitleAt(ABA_BANIMENTOS, tituloComContagem("Pedidos de banimento", pedidos.size()));
        });
    }

    /** Ex.: "Pedidos de banimento (2)"; sem número quando não há pedidos. */
    private static String tituloComContagem(String titulo, int quantidade) {
        return quantidade == 0 ? titulo : titulo + " (" + quantidade + ")";
    }
}
