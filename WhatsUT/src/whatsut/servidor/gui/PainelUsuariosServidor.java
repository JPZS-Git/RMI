package whatsut.servidor.gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

import whatsut.Aparencia;
import whatsut.comum.dto.UsuarioInfo;

/** Usuários cadastrados com o status: online, offline ou banido. */
public final class PainelUsuariosServidor extends JPanel {

    private static final String ONLINE = "Online";
    private static final String OFFLINE = "Offline";
    private static final String BANIDO = "Banido";

    private final DefaultTableModel modelo = new DefaultTableModel(new Object[] {"Usuário", "Status"}, 0);

    public PainelUsuariosServidor() {
        super(new BorderLayout());
        setBorder(BorderFactory.createTitledBorder("Usuários"));
        JTable tabela = new JTable(modelo);
        tabela.setDefaultEditor(Object.class, null); // somente leitura
        tabela.getColumnModel().getColumn(1).setCellRenderer(new RenderizadorStatus());
        add(new JScrollPane(tabela), BorderLayout.CENTER);
    }

    public void atualizar(List<UsuarioInfo> ativos, List<String> banidos) {
        modelo.setRowCount(0);
        for (UsuarioInfo usuario : ativos) {
            modelo.addRow(new Object[] {usuario.getNome(), usuario.isOnline() ? ONLINE : OFFLINE});
        }
        for (String banido : banidos) {
            modelo.addRow(new Object[] {banido, BANIDO});
        }
    }

    /** Pinta o status: verde para online, cinza para offline, vermelho para banido. */
    private static class RenderizadorStatus extends DefaultTableCellRenderer {

        @Override
        public Component getTableCellRendererComponent(JTable tabela, Object valor, boolean selecionado,
                                                       boolean comFoco, int linha, int coluna) {
            super.getTableCellRendererComponent(tabela, valor, selecionado, comFoco, linha, coluna);
            if (!selecionado) {
                setForeground(corDoStatus(String.valueOf(valor)));
            }
            return this;
        }

        private static Color corDoStatus(String status) {
            return switch (status) {
                case ONLINE -> Aparencia.COR_ONLINE;
                case BANIDO -> Aparencia.COR_BANIDO;
                default -> Aparencia.COR_OFFLINE;
            };
        }
    }
}
