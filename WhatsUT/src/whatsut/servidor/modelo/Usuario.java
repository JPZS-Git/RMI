package whatsut.servidor.modelo;

import whatsut.comum.ClienteCallback;

/** Usuário cadastrado, como o servidor o guarda. Não é sincronizado: quem o protege são os gerenciadores. */
public class Usuario {

    private final String nome;
    private final byte[] hashSenha;
    private final byte[] salt;
    // Stub que aponta para o objeto de callback na máquina do cliente; null quando offline.
    private ClienteCallback callback;
    private boolean banido;

    public Usuario(String nome, byte[] hashSenha, byte[] salt) {
        this.nome = nome;
        this.hashSenha = hashSenha;
        this.salt = salt;
    }

    public void conectar(ClienteCallback callback) {
        this.callback = callback;
    }

    public void desconectar() {
        callback = null;
    }

    public boolean isOnline() {
        return callback != null;
    }

    public void banir() {
        banido = true;
    }

    public void desbanir() {
        banido = false;
    }

    public String getNome() {
        return nome;
    }

    public byte[] getHashSenha() {
        return hashSenha;
    }

    public byte[] getSalt() {
        return salt;
    }

    public ClienteCallback getCallback() {
        return callback;
    }

    public boolean isBanido() {
        return banido;
    }
}
