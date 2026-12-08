package comum;

import java.io.Serializable;

// Mensagem de chat (privada ou de grupo) que viaja do servidor para o cliente.
public class Mensagem implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String remetente;
    private final String destino;
    private final String texto;
    private final String hora;
    private final boolean deGrupo;

    // Cria-se a mensagem; o destino é o outro usuário (privada) ou o nome do grupo.
    public Mensagem(String remetente, String destino, String texto, String hora, boolean deGrupo) {
        this.remetente = remetente;
        this.destino = destino;
        this.texto = texto;
        this.hora = hora;
        this.deGrupo = deGrupo;
    }

    // Devolve-se quem enviou a mensagem.
    public String getRemetente() {
        return remetente;
    }

    // Devolve-se o destino: o outro usuário ou o grupo.
    public String getDestino() {
        return destino;
    }

    // Devolve-se o texto da mensagem.
    public String getTexto() {
        return texto;
    }

    // Devolve-se a hora (HH:mm) marcada pelo relógio do servidor.
    public String getHora() {
        return hora;
    }

    // Diz-se se a mensagem é de grupo (true) ou privada (false).
    public boolean isDeGrupo() {
        return deGrupo;
    }
}
