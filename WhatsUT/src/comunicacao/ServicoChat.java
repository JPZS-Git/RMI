package comunicacao;

import java.rmi.*;
import java.security.PublicKey;
import java.util.List;

import comum.*;

// Interface remota do servidor: tudo o que o cliente pode pedir (o cliente só conhece esta interface, nunca a classe real).
public interface ServicoChat extends Remote {

    // Devolve-se a chave pública RSA, que o cliente usa para cifrar a senha.
    PublicKey obterChavePublica() throws RemoteException;

    // Cadastra-se um usuário novo; a senha chega cifrada.
    void cadastrar(String nome, byte[] senhaCifrada) throws RemoteException, ChatException;

    // Faz-se o login e devolve-se o token da sessão; o callback vai por referência (o servidor recebe um stub).
    String login(String nome, byte[] senhaCifrada, ClienteCallback callback) throws RemoteException, ChatException;

    // Encerra-se a sessão: o usuário fica offline.
    void logout(String token) throws RemoteException;

    // Envia-se uma mensagem privada a outro usuário.
    void enviarPrivado(String token, String destinatario, String texto) throws RemoteException, ChatException;

    // Devolve-se o histórico da conversa privada com outro usuário.
    List<Mensagem> historicoPrivado(String token, String outroUsuario) throws RemoteException, ChatException;

    // Envia-se um arquivo (em byte[]) a outro usuário que esteja online.
    void enviarArquivo(String token, String destinatario, String nomeArquivo, byte[] conteudo)
            throws RemoteException, ChatException;

    // Cria-se um grupo; quem cria vira o admin e escolhe a regra de sucessão.
    void criarGrupo(String token, String nomeGrupo, RegraSucessao regra) throws RemoteException, ChatException;

    // Pede-se para entrar em um grupo; o admin decide.
    void pedirEntrada(String token, String nomeGrupo) throws RemoteException, ChatException;

    // O admin aceita ou recusa um pedido de entrada.
    void responderPedido(String token, String nomeGrupo, String solicitante, boolean aceitar)
            throws RemoteException, ChatException;

    // Envia-se uma mensagem a todos os membros do grupo.
    void enviarGrupo(String token, String nomeGrupo, String texto) throws RemoteException, ChatException;

    // Devolve-se o histórico do grupo (só para membros).
    List<Mensagem> historicoGrupo(String token, String nomeGrupo) throws RemoteException, ChatException;

    // O membro sai do grupo; se for o admin, vale a regra de sucessão.
    void sairGrupo(String token, String nomeGrupo) throws RemoteException, ChatException;

    // O admin bane um membro do grupo.
    void banirDoGrupo(String token, String nomeGrupo, String nomeMembro) throws RemoteException, ChatException;

    // Pede-se ao servidor o banimento de um usuário da aplicação; o operador decide.
    void pedirBanimento(String token, String nomeAlvo, String motivo) throws RemoteException, ChatException;
}
