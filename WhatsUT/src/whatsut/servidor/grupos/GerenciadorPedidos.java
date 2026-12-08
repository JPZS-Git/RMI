package whatsut.servidor.grupos;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import whatsut.comum.dto.PedidoEntrada;

/** Pedidos de entrada pendentes. Não é sincronizado: só é usado dentro do lock do GerenciadorGrupos. */
public class GerenciadorPedidos {

    // Grupo -> quem pediu para entrar, na ordem de chegada.
    private final Map<String, Set<String>> pedidosPorGrupo = new HashMap<>();

    public boolean temPedido(String grupo, String usuario) {
        return pedidosPorGrupo.getOrDefault(grupo, Set.of()).contains(usuario);
    }

    public void adicionarPedido(String grupo, String usuario) {
        pedidosPorGrupo.computeIfAbsent(grupo, chave -> new LinkedHashSet<>()).add(usuario);
    }

    /** Devolve false se o pedido não existia. */
    public boolean removerPedido(String grupo, String usuario) {
        Set<String> solicitantes = pedidosPorGrupo.get(grupo);
        return solicitantes != null && solicitantes.remove(usuario);
    }

    public List<PedidoEntrada> pedidosDoGrupo(String grupo) {
        List<PedidoEntrada> pedidos = new ArrayList<>();
        for (String solicitante : pedidosPorGrupo.getOrDefault(grupo, Set.of())) {
            pedidos.add(new PedidoEntrada(grupo, solicitante));
        }
        return pedidos;
    }

    /** Grupo eliminado: os pedidos dele caem. */
    public void cancelarPedidosDoGrupo(String grupo) {
        pedidosPorGrupo.remove(grupo);
    }
}
