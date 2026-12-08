package whatsut.comum;

/**
 * Erro de regra de negócio (ex.: senha incorreta). Falhas de comunicação são RemoteException.
 * Como toda exceção é Serializable, o RMI a lança no servidor e a entrega ao cliente.
 */
public class ChatException extends Exception {

    private static final long serialVersionUID = 1L;

    public ChatException(String mensagem) {
        super(mensagem);
    }
}
