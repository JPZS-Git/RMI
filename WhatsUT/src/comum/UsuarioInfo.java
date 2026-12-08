package comum;

import java.io.Serializable;

// O que o cliente sabe de um usuário: o nome e se está online.
public class UsuarioInfo implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String nome;
    private final boolean online;

    // Cria-se a informação do usuário.
    public UsuarioInfo(String nome, boolean online) {
        this.nome = nome;
        this.online = online;
    }

    // Devolve-se o nome do usuário.
    public String getNome() {
        return nome;
    }

    // Diz-se se o usuário está online.
    public boolean isOnline() {
        return online;
    }
}
