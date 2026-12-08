package cliente;

import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.util.List;
import javax.swing.SwingUtilities;

import comum.*;
import comunicacao.ClienteCallback;

// Objeto remoto do cliente: o servidor chama estes métodos (callback) e cada um repassa o aviso à tela na thread do Swing.
public class ClienteCallbackImpl extends UnicastRemoteObject implements ClienteCallback {

    // UnicastRemoteObject é Serializable, mas este objeto nunca viaja: o servidor recebe só o stub dele.
    private static final long serialVersionUID = 1L;

    private final TelaPrincipal tela;

    // Cria-se o callback; o super() exporta o objeto para o servidor poder chamá-lo pela rede.
    public ClienteCallbackImpl(TelaPrincipal tela) throws RemoteException {
        super();
        this.tela = tela;
    }

    // Recebe-se uma mensagem nova e mostra-se na conversa, se ela estiver aberta.
    @Override
    public void receberMensagem(Mensagem mensagem) throws RemoteException {
        SwingUtilities.invokeLater(() -> tela.mostrarMensagemRecebida(mensagem));
    }

    // Recebe-se um arquivo e salva-se na pasta "recebidos".
    @Override
    public void receberArquivo(String remetente, String nomeArquivo, byte[] conteudo) throws RemoteException {
        SwingUtilities.invokeLater(() -> tela.salvarArquivoRecebido(remetente, nomeArquivo, conteudo));
    }

    // Recebe-se a lista de usuários atualizada.
    @Override
    public void usuariosAtualizados(List<UsuarioInfo> usuarios) throws RemoteException {
        SwingUtilities.invokeLater(() -> tela.atualizarUsuarios(usuarios));
    }

    // Recebe-se a lista de grupos atualizada.
    @Override
    public void gruposAtualizados(List<GrupoInfo> grupos) throws RemoteException {
        SwingUtilities.invokeLater(() -> tela.atualizarGrupos(grupos));
    }

    // O admin recebe um pedido de entrada e responde na hora.
    @Override
    public void novoPedidoEntrada(String nomeGrupo, String solicitante) throws RemoteException {
        SwingUtilities.invokeLater(() -> tela.perguntarPedidoEntrada(nomeGrupo, solicitante));
    }

    // Recebe-se um aviso em texto e mostra-se ao usuário.
    @Override
    public void aviso(String texto) throws RemoteException {
        SwingUtilities.invokeLater(() -> tela.mostrarAviso(texto));
    }

    // O usuário foi banido: mostra-se o motivo e volta-se ao login.
    @Override
    public void banidoDaAplicacao(String motivo) throws RemoteException {
        SwingUtilities.invokeLater(() -> tela.voltarAoLogin("Você foi banido do WhatsUT.\nMotivo: " + motivo));
    }

    // O servidor vai parar: avisa-se o usuário e volta-se ao login.
    @Override
    public void servidorEncerrando() throws RemoteException {
        SwingUtilities.invokeLater(() -> tela.voltarAoLogin("O servidor foi encerrado."));
    }

    // Não se faz nada: responder já prova ao servidor que este cliente está vivo.
    @Override
    public void ping() throws RemoteException {
    }
}
