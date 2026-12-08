package whatsut.cliente.gui;

import java.awt.Component;

import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JScrollPane;

import whatsut.comum.dto.GrupoInfo;

/** Janela em que o admin escolhe o novo admin ao sair (regra "escolher um membro"). */
public final class DialogoSucessor {

    /** Devolve o membro escolhido, ou null se o admin cancelou. */
    public static String escolher(Component tela, GrupoInfo grupo, String admin) {
        String[] outrosMembros = grupo.getMembros().stream()
                .filter(membro -> !membro.equals(admin))
                .toArray(String[]::new);
        JList<String> listaMembros = new JList<>(outrosMembros);
        listaMembros.setSelectedIndex(0);
        int resposta = JOptionPane.showConfirmDialog(tela, new JScrollPane(listaMembros),
                "Escolha o novo admin de " + grupo.getNome(), JOptionPane.OK_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE);
        return resposta == JOptionPane.OK_OPTION ? listaMembros.getSelectedValue() : null;
    }
}
