package whatsut.servidor.gui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

import whatsut.comum.ChatException;
import whatsut.servidor.modelo.PedidoBanimento;
import whatsut.servidor.rmi.ServidorRMI;

/** Pedidos de banimento (o operador aceita ou recusa) e a lista de banidos (com Desbanir). */
public final class PainelBanimentos extends JPanel {

    private final ServidorRMI servidor;
    private final DefaultTableModel modeloPedidos = new DefaultTableModel(new Object[] {"Quem pediu", "Contra", "Motivo"}, 0);
    private final JTable tabelaPedidos = new JTable(modeloPedidos);
    // Guarda os pedidos na mesma ordem das linhas da tabela.
    private final List<PedidoBanimento> pedidosExibidos = new ArrayList<>();
    private final DefaultListModel<String> modeloBanidos = new DefaultListModel<>();
    private final JList<String> listaBanidos = new JList<>(modeloBanidos);

    public PainelBanimentos(ServidorRMI servidor) {
        super(new GridLayout(2, 1, 0, 12));
        this.servidor = servidor;
        tabelaPedidos.setDefaultEditor(Object.class, null); // somente leitura
        add(montarSecaoPedidos());
        add(montarSecaoBanidos());
    }

    public void atualizarPedidos(List<PedidoBanimento> pedidos) {
        pedidosExibidos.clear();
        pedidosExibidos.addAll(pedidos);
        modeloPedidos.setRowCount(0);
        for (PedidoBanimento pedido : pedidos) {
            modeloPedidos.addRow(new Object[] {pedido.getSolicitante(), pedido.getAlvo(), pedido.getMotivo()});
        }
    }

    public void atualizarBanidos(List<String> banidos) {
        modeloBanidos.clear();
        modeloBanidos.addAll(banidos);
    }

    private JPanel montarSecaoPedidos() {
        JButton botaoAceitar = new JButton("Aceitar (banir)");
        JButton botaoRecusar = new JButton("Recusar");
        botaoAceitar.addActionListener(evento -> responder(true));
        botaoRecusar.addActionListener(evento -> responder(false));
        return montarSecao("Pedidos de banimento", new JScrollPane(tabelaPedidos), botaoRecusar, botaoAceitar);
    }

    private JPanel montarSecaoBanidos() {
        JButton botaoDesbanir = new JButton("Desbanir");
        botaoDesbanir.addActionListener(evento -> desbanir());
        return montarSecao("Banidos", new JScrollPane(listaBanidos), botaoDesbanir);
    }

    private void responder(boolean aceitar) {
        int linha = tabelaPedidos.getSelectedRow();
        if (linha < 0) {
            JOptionPane.showMessageDialog(this, "Selecione um pedido.");
            return;
        }
        PedidoBanimento pedido = pedidosExibidos.get(linha);
        try {
            servidor.responderPedidoBanimento(pedido.getSolicitante(), pedido.getAlvo(), aceitar);
        } catch (ChatException erro) {
            JOptionPane.showMessageDialog(this, erro.getMessage(), "Não foi possível", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void desbanir() {
        String usuario = listaBanidos.getSelectedValue();
        if (usuario == null) {
            JOptionPane.showMessageDialog(this, "Selecione um usuário banido.");
            return;
        }
        servidor.desbanir(usuario);
    }

    /** Seção com título, a lista no centro e os botões embaixo, à direita. */
    private static JPanel montarSecao(String titulo, JScrollPane conteudo, JButton... botoes) {
        JPanel barraDeBotoes = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        for (JButton botao : botoes) {
            barraDeBotoes.add(botao);
        }
        JPanel secao = new JPanel(new BorderLayout(0, 8));
        secao.setBorder(BorderFactory.createTitledBorder(titulo));
        secao.add(conteudo, BorderLayout.CENTER);
        secao.add(barraDeBotoes, BorderLayout.SOUTH);
        return secao;
    }
}
