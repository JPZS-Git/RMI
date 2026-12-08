package comum;

// Erro de regra de negócio (ex.: "senha incorreta"), lançado pelo servidor e entregue ao cliente pelo RMI.
public class ChatException extends Exception {

    private static final long serialVersionUID = 1L;

    // Cria-se o erro com a mensagem que será mostrada ao usuário.
    public ChatException(String mensagem) {
        super(mensagem);
    }
}
