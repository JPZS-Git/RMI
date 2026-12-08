package whatsut.cliente.rede;

import java.util.List;

import whatsut.comum.dto.Arquivo;
import whatsut.comum.dto.ConversaPrivadaInfo;
import whatsut.comum.dto.GrupoInfo;
import whatsut.comum.dto.Mensagem;
import whatsut.comum.dto.PedidoEntrada;
import whatsut.comum.dto.UsuarioInfo;

/**
 * O que a tela do cliente recebe do callback. Assim o callback não depende da tela.
 * Os métodos são chamados sempre na thread do Swing.
 */
public interface OuvinteCliente {

    void receberMensagem(Mensagem mensagem);

    void receberArquivo(Mensagem mensagem, Arquivo arquivo);

    void usuariosAtualizados(List<UsuarioInfo> usuarios);

    void conversaAtualizada(ConversaPrivadaInfo conversa);

    void grupoAtualizado(GrupoInfo grupo);

    void novoPedidoEntrada(PedidoEntrada pedido);

    void aviso(String texto);

    void voceFoiBanido(String motivo);

    void servidorEncerrando();
}
