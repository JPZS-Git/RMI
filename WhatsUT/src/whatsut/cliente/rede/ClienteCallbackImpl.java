package whatsut.cliente.rede;

import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.util.List;

import javax.swing.SwingUtilities;

import whatsut.comum.ClienteCallback;
import whatsut.comum.dto.Arquivo;
import whatsut.comum.dto.ConversaPrivadaInfo;
import whatsut.comum.dto.GrupoInfo;
import whatsut.comum.dto.Mensagem;
import whatsut.comum.dto.PedidoEntrada;
import whatsut.comum.dto.UsuarioInfo;

/**
 * Objeto remoto do cliente (callback). Ao ser criado, é exportado: o servidor recebe um stub dele
 * e chama estes métodos pela rede. As chamadas chegam em threads do RMI, por isso cada uma é
 * repassada à tela na thread do Swing.
 */
public final class ClienteCallbackImpl extends UnicastRemoteObject implements ClienteCallback {

    // UnicastRemoteObject é Serializable, mas este objeto nunca viaja: quem viaja é o stub.
    private static final long serialVersionUID = 1L;

    private final transient OuvinteCliente ouvinte;

    public ClienteCallbackImpl(OuvinteCliente ouvinte) throws RemoteException {
        this.ouvinte = ouvinte;
    }

    @Override
    public void receberMensagem(Mensagem mensagem) {
        SwingUtilities.invokeLater(() -> ouvinte.receberMensagem(mensagem));
    }

    @Override
    public void receberArquivo(Mensagem mensagem, Arquivo arquivo) {
        SwingUtilities.invokeLater(() -> ouvinte.receberArquivo(mensagem, arquivo));
    }

    @Override
    public void usuariosAtualizados(List<UsuarioInfo> usuarios) {
        SwingUtilities.invokeLater(() -> ouvinte.usuariosAtualizados(usuarios));
    }

    @Override
    public void conversaAtualizada(ConversaPrivadaInfo conversa) {
        SwingUtilities.invokeLater(() -> ouvinte.conversaAtualizada(conversa));
    }

    @Override
    public void grupoAtualizado(GrupoInfo grupo) {
        SwingUtilities.invokeLater(() -> ouvinte.grupoAtualizado(grupo));
    }

    @Override
    public void novoPedidoEntrada(PedidoEntrada pedido) {
        SwingUtilities.invokeLater(() -> ouvinte.novoPedidoEntrada(pedido));
    }

    @Override
    public void aviso(String texto) {
        SwingUtilities.invokeLater(() -> ouvinte.aviso(texto));
    }

    @Override
    public void voceFoiBanido(String motivo) {
        SwingUtilities.invokeLater(() -> ouvinte.voceFoiBanido(motivo));
    }

    @Override
    public void servidorEncerrando() {
        SwingUtilities.invokeLater(() -> ouvinte.servidorEncerrando());
    }

    /** Não faz nada: responder à chamada já mostra ao servidor que este cliente está vivo. */
    @Override
    public void ping() {
    }
}
