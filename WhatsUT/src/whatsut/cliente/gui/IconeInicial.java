package whatsut.cliente.gui;

import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

import javax.swing.Icon;

/** Círculo colorido com a inicial do nome. A cor vem do nome: a mesma pessoa ou grupo tem sempre a mesma cor. */
public final class IconeInicial implements Icon {

    private static final int TAMANHO = 32;
    private static final Color[] CORES = {
            new Color(0x00897B), new Color(0x5C6BC0), new Color(0xD84315), new Color(0x6D4C41),
            new Color(0x8E24AA), new Color(0x1565C0), new Color(0xC2185B), new Color(0x455A64)
    };

    private final String inicial;
    private final Color cor;

    public IconeInicial(String nome) {
        this.inicial = nome.substring(0, 1).toUpperCase();
        this.cor = CORES[Math.floorMod(nome.hashCode(), CORES.length)];
    }

    @Override
    public void paintIcon(Component componente, Graphics grafico, int x, int y) {
        // Na tela o Swing entrega um Graphics2D, que permite suavizar as bordas do círculo e da letra.
        if (grafico.create() instanceof Graphics2D pincel) {
            pincel.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            pincel.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            pincel.setColor(cor);
            pincel.fillOval(x, y, TAMANHO, TAMANHO);
            pincel.setColor(Color.WHITE);
            pincel.setFont(componente.getFont().deriveFont(Font.BOLD, 14f));
            FontMetrics medidas = pincel.getFontMetrics();
            int textoX = x + (TAMANHO - medidas.stringWidth(inicial)) / 2;
            int textoY = y + (TAMANHO - medidas.getHeight()) / 2 + medidas.getAscent();
            pincel.drawString(inicial, textoX, textoY);
            pincel.dispose();
        }
    }

    @Override
    public int getIconWidth() {
        return TAMANHO;
    }

    @Override
    public int getIconHeight() {
        return TAMANHO;
    }
}
