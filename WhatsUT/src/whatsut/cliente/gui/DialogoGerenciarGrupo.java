package whatsut.cliente.gui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;

import whatsut.comum.dto.GrupoInfo;
import whatsut.comum.dto.PedidoEntrada;

/** Gerência do grupo: todos veem os membros; o admin também adiciona, exclui e responde pedidos de entrada. */
public final class DialogoGerenciarGrupo extends JDialog {

    private final TelaPrincipal tela;
    private final String nomeGrupo;
    private final boolean souAdmin;
    private final JLabel rotuloAdmin = new JLabel();
    private final DefaultListModel<String> modeloMembros = new DefaultListModel<>();
    private final JList<String> listaMembros = new JList<>(modeloMembros);
    private final DefaultListCellRenderer renderizadorPadrao = new DefaultListCellRenderer();
    private final DefaultListModel<PedidoEntrada> modeloPedidos = new DefaultListModel<>();
    private final JList<PedidoEntrada> listaPedidos = new JList<>(modeloPedidos);

    public DialogoGerenciarGrupo(TelaPrincipal tela, GrupoInfo grupo) {
        super(tela, "Gerenciar " + grupo.getNome(), true);
        this.tela = tela;
        this.nomeGrupo = grupo.getNome();
        this.souAdmin = grupo.isAdmin(tela.getEu());

        JTabbedPane abas = new JTabbedPane();
        abas.addTab("Membros", montarAbaMembros());
        if (souAdmin) {
            abas.addTab("Pedidos de entrada", montarAbaPedidos());
        }
        abas.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        setContentPane(abas);
        recarregar();
        setSize(460, 400);
        setLocationRelativeTo(tela);
    }

    private JPanel montarAbaMembros() {
        // Só o texto mostrado ganha "(eu)": o item da lista continua sendo o nome, usado em Excluir.
        listaMembros.setCellRenderer((lista, membro, indice, selecionado, comFoco) -> {
            renderizadorPadrao.getListCellRendererComponent(lista, tela.isEu(membro) ? membro + " (eu)" : membro,
                    indice, selecionado, comFoco);
            renderizadorPadrao.setIcon(new IconeInicial(membro));
            renderizadorPadrao.setIconTextGap(10);
            renderizadorPadrao.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
            return renderizadorPadrao;
        });
        JPanel aba = new JPanel(new BorderLayout(0, 8));
        aba.add(rotuloAdmin, BorderLayout.NORTH);
        aba.add(new JScrollPane(listaMembros), BorderLayout.CENTER);
        if (souAdmin) {
            JPanel botoes = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
            botoes.add(criarBotao("Adicionar...", () -> adicionarMembro()));
            botoes.add(criarBotao("Excluir", () -> excluirMembro()));
            aba.add(botoes, BorderLayout.SOUTH);
        }
        return aba;
    }

    private JPanel montarAbaPedidos() {
        JPanel botoes = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        botoes.add(criarBotao("Recusar", () -> responderPedido(false)));
        botoes.add(criarBotao("Aceitar", () -> responderPedido(true)));
        JPanel aba = new JPanel(new BorderLayout(0, 8));
        aba.add(new JScrollPane(listaPedidos), BorderLayout.CENTER);
        aba.add(botoes, BorderLayout.SOUTH);
        return aba;
    }

    /** O admin escolhe entre os usuários que ainda não estão no grupo. */
    private void adicionarMembro() {
        List<String> candidatos = tela.getNomesDosUsuarios().stream()
                .filter(usuario -> !modeloMembros.contains(usuario))
                .toList();
        if (candidatos.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Todos os usuários já estão no grupo.");
            return;
        }
        JComboBox<String> escolha = new JComboBox<>(candidatos.toArray(String[]::new));
        int resposta = JOptionPane.showConfirmDialog(this, escolha, "Adicionar membro", JOptionPane.OK_CANCEL_OPTION);
        String usuario = escolha.getItemAt(escolha.getSelectedIndex());
        if (resposta == JOptionPane.OK_OPTION) {
            executarERecarregar(() -> tela.getServico().adicionarMembro(tela.getToken(), nomeGrupo, usuario));
        }
    }

    private void excluirMembro() {
        String membro = listaMembros.getSelectedValue();
        if (membro == null) {
            JOptionPane.showMessageDialog(this, "Selecione um membro.");
            return;
        }
        executarERecarregar(() -> tela.getServico().excluirMembro(tela.getToken(), nomeGrupo, membro));
    }

    private void responderPedido(boolean aceitar) {
        PedidoEntrada pedido = listaPedidos.getSelectedValue();
        if (pedido == null) {
            JOptionPane.showMessageDialog(this, "Selecione um pedido.");
            return;
        }
        boolean respondeu = executarERecarregar(() -> tela.getServico().responderPedidoEntrada(tela.getToken(),
                nomeGrupo, pedido.getSolicitante(), aceitar));
        if (respondeu) {
            tela.limparAviso(); // tira "Fulano pediu para entrar..." da barra de avisos
        }
    }

    private boolean executarERecarregar(ChamadaRemota.Acao acao) {
        boolean executou = ChamadaRemota.executar(this, acao);
        if (executou) {
            recarregar();
        }
        return executou;
    }

    /** Busca no servidor os membros atuais e, para o admin, os pedidos de entrada pendentes. */
    private void recarregar() {
        List<GrupoInfo> grupos = ChamadaRemota.consultar(this, () -> tela.getServico().listarGrupos(tela.getToken()));
        if (grupos == null) {
            return;
        }
        for (GrupoInfo grupo : grupos) {
            if (grupo.getNome().equals(nomeGrupo)) {
                rotuloAdmin.setText(grupo.getAdmin() == null ? "Grupo eliminado" : "Admin: " + grupo.getAdmin());
                modeloMembros.clear();
                modeloMembros.addAll(grupo.getMembros());
            }
        }
        if (souAdmin) {
            List<PedidoEntrada> pedidos = ChamadaRemota.consultar(this,
                    () -> tela.getServico().listarPedidosEntrada(tela.getToken(), nomeGrupo));
            modeloPedidos.clear();
            if (pedidos != null) {
                modeloPedidos.addAll(pedidos);
            }
        }
    }

    private static JButton criarBotao(String texto, Runnable acao) {
        JButton botao = new JButton(texto);
        botao.addActionListener(evento -> acao.run());
        return botao;
    }
}
