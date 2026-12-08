package servidor;

import comunicacao.ClienteCallback;

// Usuário cadastrado, como o servidor o guarda na memória (a senha em si nunca é guardada).
public class Usuario {

    private final String nome;
    private final byte[] salt;
    private final byte[] hashSenha;
    // Stub que aponta para o callback na máquina do cliente; null quando o usuário está offline.
    private ClienteCallback callback;
    private boolean banido;

    // Cria-se o usuário com o salt e o hash da senha.
    public Usuario(String nome, byte[] salt, byte[] hashSenha) {
        this.nome = nome;
        this.salt = salt;
        this.hashSenha = hashSenha;
    }

    // Devolve-se o nome como foi cadastrado.
    public String getNome() {
        return nome;
    }

    // Devolve-se o salt misturado à senha no cálculo do hash.
    public byte[] getSalt() {
        return salt;
    }

    // Devolve-se o hash guardado da senha.
    public byte[] getHashSenha() {
        return hashSenha;
    }

    // Devolve-se o stub do callback (null se offline).
    public ClienteCallback getCallback() {
        return callback;
    }

    // Guarda-se o stub do callback no login, ou null na saída.
    public void setCallback(ClienteCallback callback) {
        this.callback = callback;
    }

    // Diz-se se o usuário está online (tem um callback guardado).
    public boolean isOnline() {
        return callback != null;
    }

    // Diz-se se o usuário foi banido da aplicação.
    public boolean isBanido() {
        return banido;
    }

    // Marca-se o usuário como banido da aplicação.
    public void banir() {
        banido = true;
    }

    // Descreve-se a situação do usuário para a tela do servidor.
    public String getSituacao() {
        if (banido) {
            return "banido";
        }
        return isOnline() ? "online" : "offline";
    }
}
