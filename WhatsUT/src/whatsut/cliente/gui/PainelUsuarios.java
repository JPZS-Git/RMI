package whatsut.cliente.gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ListCellRenderer;

import whatsut.Aparencia;
import whatsut.comum.dto.ConversaPrivadaInfo;
import whatsut.comum.dto.UsuarioInfo;

/** Lista dos outros usuários (online/offline) e as conversas com banidos, que ficam só para leitura. */
public final class PainelUsuarios extends JPanel {

    private final TelaPrincipal tela;
    private final DefaultListModel<UsuarioInfo> modeloUsuarios = new DefaultListModel<>();
    private final JList<UsuarioInfo> listaUsuarios = new JList<>(modeloUsuarios);
    private final DefaultListModel<ConversaPrivadaInfo> modeloSomenteLeitura = new DefaultListModel<>();
    private final JList<ConversaPrivadaInfo> listaSomenteLeitura = new JList<>(modeloSomenteLeitura);
    private final Set<String> naoLidas = new HashSet<>();

    public PainelUsuarios(TelaPrincipal tela) {
        super(new BorderLayout(0, 8));
        this.tela = tela;
        listaUsuarios.setCellRenderer(new RenderizadorUsuario());
        listaUsuarios.addListSelectionListener(evento -> {
            UsuarioInfo usuario = listaUsuarios.getSelectedValue();
            if (!evento.getValueIsAdjusting() && usuario != null) {
                tela.abrirConversaPrivada(usuario.getNome(), true);
            }
        });
        listaSomenteLeitura.addListSelectionListener(evento -> {
            ConversaPrivadaInfo conversa = listaSomenteLeitura.getSelectedValue();
            if (!evento.getValueIsAdjusting() && conversa != null) {
                tela.abrirConversaPrivada(conversa.getOutroUsuario(), false);
            }
        });

        JScrollPane rolagemSomenteLeitura = new JScrollPane(listaSomenteLeitura);
        rolagemSomenteLeitura.setPreferredSize(new Dimension(0, 80));
        JPanel secaoSomenteLeitura = new JPanel(new BorderLayout());
        secaoSomenteLeitura.setBorder(BorderFactory.createTitledBorder("Conversas encerradas (banidos)"));
        secaoSomenteLeitura.add(rolagemSomenteLeitura, BorderLayout.CENTER);

        JButton botaoBanimento = new JButton("Pedir banimento...");
        botaoBanimento.addActionListener(evento -> pedirBanimento());

        JPanel rodape = new JPanel(new BorderLayout(0, 8));
        rodape.add(secaoSomenteLeitura, BorderLayout.CENTER);
        rodape.add(botaoBanimento, BorderLayout.SOUTH);
        add(new JScrollPane(listaUsuarios), BorderLayout.CENTER);
        add(rodape, BorderLayout.SOUTH);
    }

    /** O próprio usuário fica fora da lista: não dá para conversar consigo mesmo. */
    public void atualizarUsuarios(List<UsuarioInfo> usuarios) {
        modeloUsuarios.clear();
        for (UsuarioInfo usuario : usuarios) {
            if (!tela.isEu(usuario.getNome())) {
                modeloUsuarios.addElement(usuario);
            }
        }
    }

    /** Ao entrar: marca o que chegou enquanto estava offline; só as conversas com banidos ficam na lista de baixo. */
    public void carregarConversas(List<ConversaPrivadaInfo> conversas) {
        modeloSomenteLeitura.clear();
        for (ConversaPrivadaInfo conversa : conversas) {
            if (conversa.temMensagemNova()) {
                naoLidas.add(conversa.getOutroUsuario());
            }
            if (!conversa.isPodeEnviar()) {
                modeloSomenteLeitura.addElement(conversa);
            }
        }
    }

    /** O outro usuário foi banido (entra na lista) ou desbanido (sai da lista). */
    public void atualizarConversa(ConversaPrivadaInfo conversa) {
        for (int indice = 0; indice < modeloSomenteLeitura.size(); indice++) {
            if (modeloSomenteLeitura.get(indice).getOutroUsuario().equals(conversa.getOutroUsuario())) {
                modeloSomenteLeitura.remove(indice);
                break;
            }
        }
        if (!conversa.isPodeEnviar()) {
            modeloSomenteLeitura.addElement(conversa);
        }
    }

    public void marcarNaoLida(String usuario) {
        naoLidas.add(usuario);
        listaUsuarios.repaint();
    }

    public void desmarcarNaoLida(String usuario) {
        naoLidas.remove(usuario);
        listaUsuarios.repaint();
    }

    public List<String> getNomes() {
        List<String> nomes = new ArrayList<>();
        for (int indice = 0; indice < modeloUsuarios.size(); indice++) {
            nomes.add(modeloUsuarios.get(indice).getNome());
        }
        return nomes;
    }

    private void pedirBanimento() {
        UsuarioInfo usuario = listaUsuarios.getSelectedValue();
        if (usuario == null) {
            JOptionPane.showMessageDialog(this, "Selecione um usuário.");
            return;
        }
        String motivo = JOptionPane.showInputDialog(this, "Motivo do pedido de banimento de " + usuario.getNome() + ":");
        if (motivo == null) {
            return; // cancelou
        }
        boolean pediu = ChamadaRemota.executar(tela,
                () -> tela.getServico().pedirBanimento(tela.getToken(), usuario.getNome(), motivo));
        if (pediu) {
            JOptionPane.showMessageDialog(this, "Pedido enviado ao operador do servidor.");
        }
    }

    /** "● Ana": bolinha verde para online e cinza para offline; negrito se há mensagem nova. */
    private final class RenderizadorUsuario implements ListCellRenderer<UsuarioInfo> {

        private final DefaultListCellRenderer padrao = new DefaultListCellRenderer();

        @Override
        public Component getListCellRendererComponent(JList<? extends UsuarioInfo> lista, UsuarioInfo usuario,
                                                      int indice, boolean selecionado, boolean comFoco) {
            boolean naoLida = naoLidas.contains(usuario.getNome());
            Color corDaBolinha = usuario.isOnline() ? Aparencia.COR_ONLINE : Aparencia.COR_OFFLINE;
            // Um trecho de HTML colore só a bolinha, sem mudar a cor do nome.
            String texto = "<html><font color='" + emHexadecimal(corDaBolinha) + "'>●</font>&nbsp;"
                    + usuario.getNome()
                    + (naoLida ? "&nbsp;&nbsp;• nova mensagem" : "") + "</html>";
            padrao.getListCellRendererComponent(lista, texto, indice, selecionado, comFoco);
            padrao.setIcon(new IconeInicial(usuario.getNome()));
            padrao.setIconTextGap(10);
            padrao.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
            padrao.setFont(padrao.getFont().deriveFont(naoLida ? Font.BOLD : Font.PLAIN));
            return padrao;
        }

        private static String emHexadecimal(Color cor) {
            return String.format("#%06X", cor.getRGB() & 0xFFFFFF);
        }
    }
}
