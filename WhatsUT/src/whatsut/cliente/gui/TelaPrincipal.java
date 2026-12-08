package whatsut.cliente.gui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;

import whatsut.Aparencia;
import whatsut.cliente.SessaoCliente;
import whatsut.cliente.rede.OuvinteCliente;
import whatsut.comum.ServicoChat;
import whatsut.comum.dto.Arquivo;
import whatsut.comum.dto.ConversaPrivadaInfo;
import whatsut.comum.dto.GrupoInfo;
import whatsut.comum.dto.Mensagem;
import whatsut.comum.dto.PedidoEntrada;
import whatsut.comum.dto.UsuarioInfo;

/**
 * Janela principal do cliente: usuários e grupos à esquerda, conversa à direita.
 * É o OuvinteCliente: recebe (já na thread do Swing) tudo o que o servidor avisa pelo callback.
 */
public final class TelaPrincipal extends JFrame implements OuvinteCliente {

    private final PainelUsuarios painelUsuarios = new PainelUsuarios(this);
    private final PainelGrupos painelGrupos = new PainelGrupos(this);
    private final PainelConversa painelConversa = new PainelConversa(this);
    private final JLabel rotuloUsuario = new JLabel();
    private final JLabel barraDeAvisos = new JLabel(" ");
    // Arquivos que chegaram pelo callback: assim "Baixar" não precisa pedir de novo ao servidor.
    private final Map<String, Arquivo> arquivosRecebidos = new HashMap<>();
    private SessaoCliente sessao;
    // Nome como foi cadastrado (o login aceita maiúsculas diferentes).
    private String eu;

    public TelaPrincipal() {
        super("WhatsUT");
        montarLayout();
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent evento) {
                sessao.encerrar();
                System.exit(0);
            }
        });
    }

    /** Chamado logo depois do login: carrega as listas. Devolve false se não conseguiu (a sessão é encerrada). */
    public boolean iniciar(SessaoCliente sessao) {
        this.sessao = sessao;
        List<UsuarioInfo> usuarios = ChamadaRemota.consultar(this, () -> getServico().listarUsuarios(getToken()));
        List<ConversaPrivadaInfo> conversas = ChamadaRemota.consultar(this,
                () -> getServico().listarConversasPrivadas(getToken()));
        List<GrupoInfo> grupos = ChamadaRemota.consultar(this, () -> getServico().listarGrupos(getToken()));
        if (usuarios == null || conversas == null || grupos == null) {
            sessao.encerrar();
            return false;
        }
        eu = usuarios.stream().map(UsuarioInfo::getNome)
                .filter(nome -> nome.equalsIgnoreCase(sessao.getNome()))
                .findFirst().orElse(sessao.getNome());
        painelUsuarios.atualizarUsuarios(usuarios);
        painelUsuarios.carregarConversas(conversas);
        painelGrupos.carregar(grupos);
        rotuloUsuario.setText("Conectado como " + eu);
        setTitle("WhatsUT — " + eu);
        return true;
    }

    // --------------------------------------------------- usados pelos painéis

    public ServicoChat getServico() {
        return sessao.getServico();
    }

    public String getToken() {
        return sessao.getToken();
    }

    public String getEu() {
        return eu;
    }

    public boolean isEu(String nome) {
        return nome.equals(eu);
    }

    public List<String> getNomesDosUsuarios() {
        return painelUsuarios.getNomes();
    }

    public Arquivo arquivoRecebido(String idArquivo) {
        return arquivosRecebidos.get(idArquivo);
    }

    public void limparAviso() {
        barraDeAvisos.setText(" ");
    }

    /** Conversa a que a mensagem pertence: o outro usuário (privada) ou o grupo. */
    public String nomeDaConversa(Mensagem mensagem) {
        if (mensagem.getTipo() != Mensagem.Tipo.PRIVADA) {
            return mensagem.getDestino();
        }
        return isEu(mensagem.getRemetente()) ? mensagem.getDestino() : mensagem.getRemetente();
    }

    public void abrirConversaPrivada(String outroUsuario, boolean podeEnviar) {
        List<Mensagem> historico = ChamadaRemota.consultar(this,
                () -> getServico().historicoPrivado(getToken(), outroUsuario));
        if (historico != null) {
            painelConversa.abrirPrivada(outroUsuario, podeEnviar, historico);
            painelUsuarios.desmarcarNaoLida(outroUsuario);
        }
    }

    public void abrirConversaGrupo(GrupoInfo grupo) {
        if (!podeVerHistorico(grupo)) {
            painelConversa.mostrarGrupoSemAcesso(grupo.getNome());
            return;
        }
        List<Mensagem> historico = ChamadaRemota.consultar(this,
                () -> getServico().historicoGrupo(getToken(), grupo.getNome()));
        if (historico != null) {
            painelConversa.abrirGrupo(grupo, historico);
            painelGrupos.desmarcarNaoLida(grupo.getNome());
        }
    }

    public void fecharConversaGrupo(String nomeGrupo) {
        if (painelConversa.estaAberta(nomeGrupo, true)) {
            painelConversa.mostrarAviso("Selecione um usuário ou um grupo");
        }
    }

    // ----------------------------------------------------------- OuvinteCliente

    @Override
    public void receberMensagem(Mensagem mensagem) {
        if (painelConversa.estaAberta(mensagem)) {
            painelConversa.adicionar(mensagem);
        } else if (mensagem.getTipo() == Mensagem.Tipo.PRIVADA) {
            painelUsuarios.marcarNaoLida(nomeDaConversa(mensagem));
        } else {
            painelGrupos.marcarNaoLida(mensagem.getDestino());
        }
    }

    @Override
    public void receberArquivo(Mensagem mensagem, Arquivo arquivo) {
        arquivosRecebidos.put(mensagem.getAnexo().getId(), arquivo);
        receberMensagem(mensagem);
    }

    @Override
    public void usuariosAtualizados(List<UsuarioInfo> usuarios) {
        painelUsuarios.atualizarUsuarios(usuarios);
    }

    /** O outro foi banido (conversa só leitura) ou desbanido (conversa antiga apagada): recarrega se estiver aberta. */
    @Override
    public void conversaAtualizada(ConversaPrivadaInfo conversa) {
        painelUsuarios.atualizarConversa(conversa);
        if (painelConversa.estaAberta(conversa.getOutroUsuario(), false)) {
            abrirConversaPrivada(conversa.getOutroUsuario(), conversa.isPodeEnviar());
        }
    }

    /** Se o grupo está aberto, recarrega: ex.: o pedido foi aceito e a conversa passa a aparecer. */
    @Override
    public void grupoAtualizado(GrupoInfo grupo) {
        painelGrupos.atualizar(grupo);
        if (painelConversa.estaAberta(grupo.getNome(), true)) {
            abrirConversaGrupo(grupo);
        }
    }

    @Override
    public void novoPedidoEntrada(PedidoEntrada pedido) {
        avisar(pedido.getSolicitante() + " pediu para entrar em " + pedido.getGrupo() + " (veja em Gerenciar)");
    }

    @Override
    public void aviso(String texto) {
        avisar(texto);
    }

    @Override
    public void voceFoiBanido(String motivo) {
        JOptionPane.showMessageDialog(this, "Você foi banido do WhatsUT.\nMotivo: " + motivo, "Banido",
                JOptionPane.WARNING_MESSAGE);
        voltarAoLogin(false);
    }

    @Override
    public void servidorEncerrando() {
        JOptionPane.showMessageDialog(this, "O servidor foi encerrado.", "WhatsUT", JOptionPane.INFORMATION_MESSAGE);
        voltarAoLogin(false);
    }

    // -------------------------------------------------------------- auxiliares

    /** Membro vê tudo; quem saiu ou foi excluído vê o histórico até a saída. */
    private static boolean podeVerHistorico(GrupoInfo grupo) {
        GrupoInfo.Situacao situacao = grupo.getSituacao();
        return situacao == GrupoInfo.Situacao.MEMBRO || situacao == GrupoInfo.Situacao.SAIU
                || situacao == GrupoInfo.Situacao.EXCLUIDO;
    }

    private void avisar(String texto) {
        barraDeAvisos.setText(texto);
    }

    /** Com logout quando o usuário sai; sem logout quando o servidor encerrou ou o baniu. */
    private void voltarAoLogin(boolean fazerLogout) {
        if (fazerLogout) {
            sessao.encerrar();
        } else {
            sessao.fecharCallback();
        }
        dispose();
        new TelaLogin().setVisible(true);
    }

    private void montarLayout() {
        rotuloUsuario.setFont(rotuloUsuario.getFont().deriveFont(Font.BOLD, 16f));
        rotuloUsuario.setForeground(Aparencia.COR_DESTAQUE);
        JButton botaoSair = new JButton("Sair");
        botaoSair.addActionListener(evento -> voltarAoLogin(true));
        JPanel cabecalho = new JPanel(new BorderLayout());
        cabecalho.add(rotuloUsuario, BorderLayout.WEST);
        cabecalho.add(botaoSair, BorderLayout.EAST);

        JTabbedPane abas = new JTabbedPane();
        abas.addTab("Usuários", painelUsuarios);
        abas.addTab("Grupos", painelGrupos);
        abas.setPreferredSize(new Dimension(340, 0));

        barraDeAvisos.setForeground(Aparencia.COR_DESTAQUE);

        JPanel conteudo = new JPanel(new BorderLayout(12, 12));
        conteudo.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        conteudo.add(cabecalho, BorderLayout.NORTH);
        conteudo.add(abas, BorderLayout.WEST);
        conteudo.add(painelConversa, BorderLayout.CENTER);
        conteudo.add(barraDeAvisos, BorderLayout.SOUTH);
        setContentPane(conteudo);
        setSize(1000, 650);
        setLocationRelativeTo(null);
    }
}
