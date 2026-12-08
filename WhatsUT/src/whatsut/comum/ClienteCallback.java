package whatsut.comum;

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;

import whatsut.comum.dto.Arquivo;
import whatsut.comum.dto.ConversaPrivadaInfo;
import whatsut.comum.dto.GrupoInfo;
import whatsut.comum.dto.Mensagem;
import whatsut.comum.dto.PedidoEntrada;
import whatsut.comum.dto.UsuarioInfo;

/**
 * Interface remota de callback: tudo o que o servidor pode avisar ao cliente.
 * O cliente exporta um objeto que a implementa e o envia no login; o servidor guarda o stub dele.
 */
public interface ClienteCallback extends Remote {

    /** Mensagem nova: privada, de grupo ou aviso automático. */
    void receberMensagem(Mensagem mensagem) throws RemoteException;

    /** Arquivo recebido no chat privado, com o conteúdo completo. */
    void receberArquivo(Mensagem mensagem, Arquivo arquivo) throws RemoteException;

    /** A lista de usuários mudou. */
    void usuariosAtualizados(List<UsuarioInfo> usuarios) throws RemoteException;

    /** Uma conversa privada mudou (ex.: virou só leitura porque o outro foi banido). */
    void conversaAtualizada(ConversaPrivadaInfo conversa) throws RemoteException;

    /** Um grupo mudou: membros, admin, eliminação ou a situação do usuário nele. */
    void grupoAtualizado(GrupoInfo grupo) throws RemoteException;

    /** Novo pedido de entrada (só o admin recebe). */
    void novoPedidoEntrada(PedidoEntrada pedido) throws RemoteException;

    /** Aviso em texto, como a resposta a um pedido. */
    void aviso(String texto) throws RemoteException;

    /** O usuário foi banido; o cliente encerra a sessão. */
    void voceFoiBanido(String motivo) throws RemoteException;

    /** O servidor foi parado; o cliente volta ao login. */
    void servidorEncerrando() throws RemoteException;

    /** Não faz nada: se voltar sem RemoteException, o cliente está vivo. */
    void ping() throws RemoteException;
}
