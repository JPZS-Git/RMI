package whatsut.cliente;

import javax.swing.SwingUtilities;

import whatsut.Aparencia;
import whatsut.cliente.gui.TelaLogin;

/** Ponto de entrada do cliente: aplica o visual e abre a tela de login. */
public class ClienteMain {

    public static void main(String[] argumentos) {
        Aparencia.aplicar();
        // Toda janela Swing deve ser criada na thread do Swing.
        SwingUtilities.invokeLater(() -> new TelaLogin().setVisible(true));
    }
}
