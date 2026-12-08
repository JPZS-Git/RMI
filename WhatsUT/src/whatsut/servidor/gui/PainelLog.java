package whatsut.servidor.gui;

import java.awt.BorderLayout;
import java.awt.Font;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;

/** Log de eventos do servidor, cada linha com o horário. */
public final class PainelLog extends JPanel {

    private static final DateTimeFormatter FORMATO_HORA = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final JTextArea areaLog = new JTextArea();

    public PainelLog() {
        super(new BorderLayout());
        areaLog.setEditable(false);
        areaLog.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        add(new JScrollPane(areaLog), BorderLayout.CENTER);
    }

    public void adicionar(String texto) {
        areaLog.append("[" + LocalTime.now().format(FORMATO_HORA) + "] " + texto + "\n");
        // Rola até a última linha.
        areaLog.setCaretPosition(areaLog.getDocument().getLength());
    }
}
