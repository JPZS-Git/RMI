package whatsut.comum.dto;

import java.io.Serializable;

/** Conversa privada vista por um participante; não dá para enviar se o outro foi banido. */
public class ConversaPrivadaInfo implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String outroUsuario;
    private final boolean podeEnviar;
    // Chegou mensagem enquanto o usuário estava offline e ele ainda não abriu a conversa.
    private final boolean temMensagemNova;

    public ConversaPrivadaInfo(String outroUsuario, boolean podeEnviar, boolean temMensagemNova) {
        this.outroUsuario = outroUsuario;
        this.podeEnviar = podeEnviar;
        this.temMensagemNova = temMensagemNova;
    }

    public String getOutroUsuario() {
        return outroUsuario;
    }

    public boolean isPodeEnviar() {
        return podeEnviar;
    }

    public boolean temMensagemNova() {
        return temMensagemNova;
    }

    @Override
    public String toString() {
        return outroUsuario;
    }
}
