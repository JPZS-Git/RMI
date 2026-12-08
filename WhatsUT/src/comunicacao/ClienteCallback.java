package comunicacao;

import java.rmi.*;
import java.util.List;

import comum.*;

// Interface remota do cliente (callback): tudo o que o servidor pode avisar ao cliente sem que ele peça.
public interface ClienteCallback extends Remote {

    // Recebe-se uma mensagem nova, privada ou de grupo.
    void receberMensagem(Mensagem mensagem) throws RemoteException;

    // Recebe-se um arquivo enviado no chat privado.
    void receberArquivo(String remetente, String nomeArquivo, byte[] conteudo) throws RemoteException;

    // Recebe-se a lista de usuários atualizada (alguém entrou, saiu ou foi banido).
    void usuariosAtualizados(List<UsuarioInfo> usuarios) throws RemoteException;

    // Recebe-se a lista de grupos atualizada.
    void gruposAtualizados(List<GrupoInfo> grupos) throws RemoteException;

    // O admin recebe um pedido de entrada no seu grupo.
    void novoPedidoEntrada(String nomeGrupo, String solicitante) throws RemoteException;

    // Recebe-se um aviso em texto (ex.: resposta a um pedido).
    void aviso(String texto) throws RemoteException;

    // O usuário foi banido da aplicação e será desconectado.
    void banidoDaAplicacao(String motivo) throws RemoteException;

    // O servidor vai ser parado.
    void servidorEncerrando() throws RemoteException;

    // Não faz nada: se responder sem RemoteException, o cliente está vivo.
    void ping() throws RemoteException;
}
