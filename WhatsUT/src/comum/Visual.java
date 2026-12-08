package comum;

import java.awt.*;
import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.plaf.nimbus.NimbusLookAndFeel;

// Cores, fonte e peças visuais comuns às telas do servidor e do cliente (esta classe não viaja pela rede).
public class Visual {

    public static final Color COR_DESTAQUE = new Color(0x00897B);
    public static final Color COR_ONLINE = new Color(0x2E7D32);
    public static final Color COR_OFFLINE = new Color(0x9E9E9E);
    public static final Color COR_MINHA_MENSAGEM = new Color(0xDDF2EF);
    public static final Font FONTE = new Font("Segoe UI", Font.PLAIN, 14);
    public static final int MARGEM = 12;

    // Aplica-se o tema Nimbus (vem no JDK) com a cor do WhatsUT e uma fonte um pouco maior.
    public static void aplicar() {
        UIManager.put("nimbusSelectionBackground", COR_DESTAQUE);
        UIManager.put("nimbusFocus", COR_DESTAQUE);
        try {
            UIManager.setLookAndFeel(new NimbusLookAndFeel());
        } catch (UnsupportedLookAndFeelException erro) {
            // Sem o Nimbus, o Swing continua com o tema padrão.
        }
        UIManager.getLookAndFeelDefaults().put("defaultFont", FONTE);
    }

    // Cria-se a faixa colorida do topo da janela, com o título em branco à esquerda.
    public static JPanel cabecalho(String titulo) {
        JLabel rotulo = new JLabel(titulo);
        rotulo.setFont(FONTE.deriveFont(Font.BOLD, 20f));
        rotulo.setForeground(Color.WHITE);
        JPanel faixa = new JPanel(new BorderLayout());
        faixa.setBackground(COR_DESTAQUE);
        faixa.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));
        faixa.add(rotulo, BorderLayout.WEST);
        return faixa;
    }

    // Cria-se um botão de destaque, na cor do WhatsUT e com letra branca.
    public static JButton botaoPrincipal(String texto) {
        JButton botao = new JButton(texto);
        botao.setBackground(COR_DESTAQUE);
        botao.setForeground(Color.WHITE);
        botao.setFont(FONTE.deriveFont(Font.BOLD));
        return botao;
    }

    // Monta-se uma seção com título, o conteúdo no centro e, se houver, os botões embaixo.
    public static JPanel secao(String titulo, JComponent conteudo, JComponent rodape) {
        JPanel secao = new JPanel(new BorderLayout(0, 8));
        secao.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createTitledBorder(titulo),
                BorderFactory.createEmptyBorder(6, 6, 6, 6)));
        secao.add(conteudo, BorderLayout.CENTER);
        if (rodape != null) {
            secao.add(rodape, BorderLayout.SOUTH);
        }
        return secao;
    }

    // Devolve-se a margem vazia usada em volta do conteúdo das janelas.
    public static Border margem() {
        return BorderFactory.createEmptyBorder(MARGEM, MARGEM, MARGEM, MARGEM);
    }
}
