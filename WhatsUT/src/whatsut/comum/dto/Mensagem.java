package whatsut.comum.dto;

import java.io.Serializable;
import java.time.LocalDateTime;

/** Mensagem do chat privado, do grupo ou aviso automático do grupo. */
public class Mensagem implements Serializable {

    private static final long serialVersionUID = 1L;

    public enum Tipo {
        /** Destino é o outro usuário. */
        PRIVADA,
        /** Destino é o grupo. */
        GRUPO,
        /** Aviso automático no grupo (ex.: "Ana entrou no grupo"); não tem remetente. */
        AVISO;

        // Sem efeito em enum (ver RegraSucessao).
        private static final long serialVersionUID = 1L;
    }

    private final Tipo tipo;
    private final String remetente;
    private final String destino;
    private final String texto;
    private final LocalDateTime dataHora;
    private final ArquivoInfo anexo;

    public Mensagem(Tipo tipo, String remetente, String destino, String texto,
                    LocalDateTime dataHora, ArquivoInfo anexo) {
        this.tipo = tipo;
        this.remetente = remetente;
        this.destino = destino;
        this.texto = texto;
        this.dataHora = dataHora;
        this.anexo = anexo;
    }

    public Tipo getTipo() {
        return tipo;
    }

    public String getRemetente() {
        return remetente;
    }

    public String getDestino() {
        return destino;
    }

    /** null quando a mensagem é só um arquivo. */
    public String getTexto() {
        return texto;
    }

    /** Data e hora definidas pelo relógio do servidor. */
    public LocalDateTime getDataHora() {
        return dataHora;
    }

    /** Arquivo anexado; null quando a mensagem é só texto. */
    public ArquivoInfo getAnexo() {
        return anexo;
    }

    public boolean temAnexo() {
        return anexo != null;
    }
}
