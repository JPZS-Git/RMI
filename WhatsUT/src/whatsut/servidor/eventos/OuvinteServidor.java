package whatsut.servidor.eventos;

import java.util.List;

import whatsut.comum.dto.UsuarioInfo;
import whatsut.servidor.modelo.PedidoBanimento;

/** Avisos do servidor para a sua tela; assim os gerenciadores não dependem da interface gráfica. */
public interface OuvinteServidor {

    /** Nova linha no log da tela do servidor. */
    void registrarLog(String texto);

    /** A lista de usuários mudou: ativos (online/offline) e banidos (só a tela do servidor mostra). */
    void usuariosAtualizados(List<UsuarioInfo> ativos, List<String> banidos);

    /** A lista de pedidos de banimento (decididos pelo operador) mudou. */
    void pedidosBanimentoAtualizados(List<PedidoBanimento> pedidos);
}
