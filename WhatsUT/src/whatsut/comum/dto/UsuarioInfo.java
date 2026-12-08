package whatsut.comum.dto;

import java.io.Serializable;

/** O que o cliente pode saber de um usuário: nome e se está online. */
public class UsuarioInfo implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String nome;
    private final boolean online;

    public UsuarioInfo(String nome, boolean online) {
        this.nome = nome;
        this.online = online;
    }

    public String getNome() {
        return nome;
    }

    public boolean isOnline() {
        return online;
    }

    @Override
    public String toString() {
        return nome;
    }
}
