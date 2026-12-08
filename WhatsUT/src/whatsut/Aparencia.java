package whatsut;

import java.awt.Color;
import java.util.Map;

import javax.swing.UIManager;

import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.FlatLightLaf;

/** Visual comum às telas do servidor e do cliente: tema FlatLaf, cor de destaque, cantos e cores de status. */
public final class Aparencia {

    public static final Color COR_DESTAQUE = new Color(0x00897B);
    public static final Color COR_ONLINE = new Color(0x2E7D32);
    public static final Color COR_OFFLINE = new Color(0x9E9E9E);
    public static final Color COR_BANIDO = new Color(0xC62828);
    public static final Color COR_MINHA_MENSAGEM = new Color(0xE0F2F1);

    /** Chamado no início do main, antes de criar qualquer janela. */
    public static void aplicar() {
        // A cor de destaque do FlatLaf (botão padrão, seleção, foco) passa a ser a do WhatsUT.
        FlatLaf.setGlobalExtraDefaults(Map.of("@accentColor", "#00897B"));
        FlatLightLaf.setup();
        UIManager.put("Component.arc", 10);
        UIManager.put("Button.arc", 10);
        UIManager.put("TextComponent.arc", 10);
        UIManager.put("ScrollBar.thumbArc", 999);
        UIManager.put("Table.rowHeight", 26);
    }
}
