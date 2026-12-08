package whatsut.servidor.usuarios;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import whatsut.comum.ChatException;

/** Sessões abertas: cada token identifica o usuário que fez login. */
public class GerenciadorSessoes {

    private final Map<String, String> usuarioPorToken = new HashMap<>();

    /** O UUID aleatório vem de um gerador criptograficamente forte: não dá para adivinhar um token. */
    public synchronized String criarSessao(String usuario) {
        String token = UUID.randomUUID().toString();
        usuarioPorToken.put(token, usuario);
        return token;
    }

    public synchronized String usuarioDoToken(String token) throws ChatException {
        String usuario = usuarioPorToken.get(token);
        if (usuario == null) {
            throw new ChatException("Sessão inválida. Faça login novamente.");
        }
        return usuario;
    }

    /** Devolve o dono da sessão encerrada; null se o token já não existia. */
    public synchronized String encerrarSessao(String token) {
        return usuarioPorToken.remove(token);
    }

    public synchronized void encerrarSessoesDe(String usuario) {
        usuarioPorToken.values().removeIf(usuarioDaSessao -> usuarioDaSessao.equals(usuario));
    }
}
