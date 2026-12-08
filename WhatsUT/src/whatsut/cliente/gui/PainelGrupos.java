package whatsut.cliente.gui;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Font;
import java.awt.GridLayout;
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

import whatsut.comum.dto.GrupoInfo;
import whatsut.comum.dto.RegraSucessao;

/** Lista de grupos com a situação do usuário em cada um, e as ações de grupo. */
public final class PainelGrupos extends JPanel {

    private final TelaPrincipal tela;
    private final DefaultListModel<GrupoInfo> modelo = new DefaultListModel<>();
    private final JList<GrupoInfo> listaGrupos = new JList<>(modelo);
    private final Set<String> naoLidas = new HashSet<>();

    public PainelGrupos(TelaPrincipal tela) {
        super(new BorderLayout(0, 8));
        this.tela = tela;
        listaGrupos.setCellRenderer(new RenderizadorGrupo());
        listaGrupos.addListSelectionListener(evento -> {
            GrupoInfo grupo = listaGrupos.getSelectedValue();
            if (!evento.getValueIsAdjusting() && grupo != null) {
                tela.abrirConversaGrupo(grupo);
            }
        });

        JPanel botoes = new JPanel(new GridLayout(0, 2, 8, 8));
        botoes.add(criarBotao("Novo grupo...", () -> new DialogoNovoGrupo(tela).setVisible(true)));
        botoes.add(criarBotao("Pedir entrada", () -> pedirEntrada()));
        botoes.add(criarBotao("Gerenciar...", () -> gerenciar()));
        botoes.add(criarBotao("Sair do grupo", () -> sair()));
        botoes.add(criarBotao("Excluir grupo", () -> excluirGrupo()));

        add(new JScrollPane(listaGrupos), BorderLayout.CENTER);
        add(botoes, BorderLayout.SOUTH);
    }

    /** Ao entrar: marca os grupos que receberam mensagem enquanto o usuário estava offline. */
    public void carregar(List<GrupoInfo> grupos) {
        modelo.clear();
        modelo.addAll(grupos);
        for (GrupoInfo grupo : grupos) {
            if (grupo.temMensagemNova()) {
                naoLidas.add(grupo.getNome());
            }
        }
    }

    /** Substitui o retrato antigo do grupo; um grupo eliminado do qual o usuário não participa some. */
    public void atualizar(GrupoInfo grupo) {
        boolean visivel = !(grupo.isEliminado() && grupo.getSituacao() == GrupoInfo.Situacao.NAO_MEMBRO);
        int indice = indiceDe(grupo.getNome());
        if (indice >= 0 && visivel) {
            modelo.set(indice, grupo);
        } else if (indice >= 0) {
            modelo.remove(indice);
        } else if (visivel) {
            modelo.addElement(grupo);
        }
    }

    public void marcarNaoLida(String grupo) {
        naoLidas.add(grupo);
        listaGrupos.repaint();
    }

    public void desmarcarNaoLida(String grupo) {
        naoLidas.remove(grupo);
        listaGrupos.repaint();
    }

    private void pedirEntrada() {
        GrupoInfo grupo = grupoSelecionado();
        if (grupo != null && ChamadaRemota.executar(tela,
                () -> tela.getServico().pedirEntrada(tela.getToken(), grupo.getNome()))) {
            JOptionPane.showMessageDialog(this, "Pedido enviado ao admin de " + grupo.getNome() + ".");
        }
    }

    private void gerenciar() {
        GrupoInfo grupo = grupoSelecionado();
        if (grupo == null) {
            return;
        }
        if (grupo.getSituacao() != GrupoInfo.Situacao.MEMBRO) {
            JOptionPane.showMessageDialog(this, "Só quem participa do grupo pode gerenciá-lo.");
            return;
        }
        new DialogoGerenciarGrupo(tela, grupo).setVisible(true);
    }

    /** Na regra "escolher um membro", o admin escolhe o sucessor antes de sair. */
    private void sair() {
        GrupoInfo grupo = grupoSelecionado();
        if (grupo == null) {
            return;
        }
        boolean precisaEscolher = grupo.isAdmin(tela.getEu())
                && grupo.getRegra() == RegraSucessao.ESCOLHER_MEMBRO && grupo.getMembros().size() > 1;
        String sucessor = null;
        if (precisaEscolher) {
            sucessor = DialogoSucessor.escolher(tela, grupo, tela.getEu());
            if (sucessor == null) {
                return; // cancelou
            }
        } else if (JOptionPane.showConfirmDialog(this, "Sair do grupo " + grupo.getNome() + "?", "Sair",
                JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        String sucessorEscolhido = sucessor;
        ChamadaRemota.executar(tela,
                () -> tela.getServico().sairGrupo(tela.getToken(), grupo.getNome(), sucessorEscolhido));
    }

    /** O grupo some só da lista deste usuário; para os outros continua igual. */
    private void excluirGrupo() {
        GrupoInfo grupo = grupoSelecionado();
        if (grupo == null || JOptionPane.showConfirmDialog(this,
                "Excluir " + grupo.getNome() + " da sua lista? O histórico também deixa de aparecer.",
                "Excluir grupo", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        if (ChamadaRemota.executar(tela, () -> tela.getServico().excluirGrupo(tela.getToken(), grupo.getNome()))) {
            modelo.removeElement(grupo);
            naoLidas.remove(grupo.getNome());
            tela.fecharConversaGrupo(grupo.getNome());
        }
    }

    private GrupoInfo grupoSelecionado() {
        GrupoInfo grupo = listaGrupos.getSelectedValue();
        if (grupo == null) {
            JOptionPane.showMessageDialog(this, "Selecione um grupo.");
        }
        return grupo;
    }

    private int indiceDe(String nomeGrupo) {
        for (int indice = 0; indice < modelo.size(); indice++) {
            if (modelo.get(indice).getNome().equals(nomeGrupo)) {
                return indice;
            }
        }
        return -1;
    }

    private static JButton criarBotao(String texto, Runnable acao) {
        JButton botao = new JButton(texto);
        botao.addActionListener(evento -> acao.run());
        return botao;
    }

    /** "Turma  —  você é o admin"; negrito se há mensagem nova. */
    private final class RenderizadorGrupo implements ListCellRenderer<GrupoInfo> {

        private final DefaultListCellRenderer padrao = new DefaultListCellRenderer();

        @Override
        public Component getListCellRendererComponent(JList<? extends GrupoInfo> lista, GrupoInfo grupo, int indice,
                                                      boolean selecionado, boolean comFoco) {
            boolean naoLida = naoLidas.contains(grupo.getNome());
            String texto = grupo.getNome() + "  —  " + descreverSituacao(grupo) + (naoLida ? "   • nova mensagem" : "");
            padrao.getListCellRendererComponent(lista, texto, indice, selecionado, comFoco);
            padrao.setIcon(new IconeInicial(grupo.getNome()));
            padrao.setIconTextGap(10);
            padrao.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
            padrao.setFont(padrao.getFont().deriveFont(naoLida ? Font.BOLD : Font.PLAIN));
            return padrao;
        }

        private String descreverSituacao(GrupoInfo grupo) {
            if (grupo.isEliminado()) {
                return "eliminado";
            }
            if (grupo.isAdmin(tela.getEu())) {
                return "você é o admin";
            }
            return switch (grupo.getSituacao()) {
                case NAO_MEMBRO -> "peça para entrar";
                case PENDENTE -> "aguardando o admin";
                case MEMBRO -> "membro";
                case SAIU -> "você saiu";
                case EXCLUIDO -> "você foi excluído";
            };
        }
    }
}
