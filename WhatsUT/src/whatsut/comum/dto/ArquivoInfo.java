package whatsut.comum.dto;

import java.io.Serializable;

/** Descrição de um arquivo do histórico, sem o conteúdo (obtido depois com baixarArquivo). */
public class ArquivoInfo implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String id;
    private final String nome;
    private final long tamanho;

    public ArquivoInfo(String id, String nome, long tamanho) {
        this.id = id;
        this.nome = nome;
        this.tamanho = tamanho;
    }

    public String getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public long getTamanho() {
        return tamanho;
    }

    /** Tamanho legível ("3 bytes", "150 KB", "5,0 MB"); usado pelo servidor e pelo cliente. */
    public static String formatarTamanho(long bytes) {
        if (bytes < 1024) {
            return bytes + " bytes";
        }
        if (bytes < 1024 * 1024) {
            return String.format("%.0f KB", bytes / 1024.0);
        }
        return String.format("%.1f MB", bytes / (1024.0 * 1024.0));
    }
}
