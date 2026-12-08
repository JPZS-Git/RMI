package comum;

import java.io.Serializable;
import java.util.*;

// Retrato de um grupo enviado aos clientes: admin, membros e pedidos de entrada pendentes.
public class GrupoInfo implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String nome;
    private final String nomeAdmin;
    // ArrayList, e não List: o tipo do campo precisa ser serializável (List é só uma interface).
    private final ArrayList<String> membros;
    private final ArrayList<String> pedidosPendentes;

    // Cria-se o retrato copiando as listas, para ele não mudar junto com o grupo do servidor.
    public GrupoInfo(String nome, String nomeAdmin, List<String> membros, List<String> pedidosPendentes) {
        this.nome = nome;
        this.nomeAdmin = nomeAdmin;
        this.membros = new ArrayList<>(membros);
        this.pedidosPendentes = new ArrayList<>(pedidosPendentes);
    }

    // Devolve-se o nome do grupo.
    public String getNome() {
        return nome;
    }

    // Devolve-se o nome do admin atual.
    public String getNomeAdmin() {
        return nomeAdmin;
    }

    // Devolve-se os membros em ordem de entrada (o primeiro é o mais antigo).
    public List<String> getMembros() {
        return membros;
    }

    // Devolve-se quem pediu para entrar e ainda espera a resposta do admin.
    public List<String> getPedidosPendentes() {
        return pedidosPendentes;
    }
}
