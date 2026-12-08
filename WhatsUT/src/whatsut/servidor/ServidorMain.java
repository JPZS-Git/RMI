package whatsut.servidor;

import javax.swing.SwingUtilities;

import whatsut.Aparencia;
import whatsut.servidor.gui.TelaServidor;

/** Ponto de entrada do servidor: aplica o visual e abre a janela. */
public class ServidorMain {

    public static void main(String[] argumentos) {
        Aparencia.aplicar();
        // Toda janela Swing deve ser criada na thread do Swing.
        SwingUtilities.invokeLater(() -> new TelaServidor().setVisible(true));
    }
}
