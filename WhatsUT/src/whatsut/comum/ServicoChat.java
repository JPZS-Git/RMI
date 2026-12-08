package whatsut.comum;

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.rmi.registry.Registry;
import java.security.PublicKey;
import java.util.List;

import whatsut.comum.dto.Arquivo;
import whatsut.comum.dto.ConversaPrivadaInfo;
import whatsut.comum.dto.GrupoInfo;
import whatsut.comum.dto.Mensagem;
import whatsut.comum.dto.PedidoEntrada;
import whatsut.comum.dto.RegraSucessao;
import whatsut.comum.dto.UsuarioInfo;

/**
 * Interface remota do servidor: tudo o que o cliente pode pedir.
 * O cliente recebe do Registry um stub que a implementa; a classe real existe só no servidor.
 * Depois de entrar, cada chamada leva o token da sessão, que identifica quem está chamando.
 */
public interface ServicoChat extends Remote {

    /** Nome com que o serviço é registrado no Registry e procurado pelo cliente. */
    String NOME_SERVICO = "WhatsUT";

    /** Porta padrão do RMI Registry (1099). */
    int PORTA_PADRAO = Registry.REGISTRY_PORT;

    /** Algoritmo de cifra da senha; cliente e servidor precisam usar exatamente o mesmo. */
    String CIFRA_SENHA = "RSA/ECB/OAEPWithSHA-256AndMGF1Padding";

    // ---------------------------------------------------------------- entrada

    /** Chave pública RSA usada pelo cliente para cifrar a senha. */
    PublicKey obterChavePublica() throws RemoteException;

    /** Cadastra o usuário, já o deixa logado e devolve o token da sessão. */
    String cadastrar(String nome, byte[] senhaCifrada, ClienteCallback callback)
            throws RemoteException, ChatException;

    /** Faz login e devolve o token. O callback vai por referência: o servidor recebe um stub. */
    String login(String nome, byte[] senhaCifrada, ClienteCallback callback)
            throws RemoteException, ChatException;

    /** Encerra a sessão; o usuário fica offline. */
    void logout(String token) throws RemoteException;

    // --------------------------------------------------------------- usuários

    /** Usuários não banidos, com status online/offline. */
    List<UsuarioInfo> listarUsuarios(String token) throws RemoteException, ChatException;

    /** Pede o banimento de alguém do aplicativo; o operador decide. */
    void pedirBanimento(String token, String alvo, String motivo)
            throws RemoteException, ChatException;

    // ----------------------------------------------------------- chat privado

    /** Envia uma mensagem de texto a outro usuário. */
    void enviarPrivado(String token, String destinatario, String texto)
            throws RemoteException, ChatException;

    /** Envia um arquivo a outro usuário (respeitando o limite de tamanho). */
    void enviarArquivo(String token, String destinatario, Arquivo arquivo)
            throws RemoteException, ChatException;

    /** Histórico da conversa com outro usuário; arquivos vêm só como descrição. */
    List<Mensagem> historicoPrivado(String token, String outroUsuario)
            throws RemoteException, ChatException;

    /** Conversas privadas existentes, indicando quais ainda aceitam mensagens. */
    List<ConversaPrivadaInfo> listarConversasPrivadas(String token)
            throws RemoteException, ChatException;

    /** Conteúdo de um arquivo do histórico. */
    Arquivo baixarArquivo(String token, String idArquivo) throws RemoteException, ChatException;

    // ----------------------------------------------------------------- grupos

    /** Cria um grupo com nome único; quem cria é o admin. */
    void criarGrupo(String token, String grupo, RegraSucessao regra)
            throws RemoteException, ChatException;

    /** Grupos da lista pública e os que o usuário já frequentou. */
    List<GrupoInfo> listarGrupos(String token) throws RemoteException, ChatException;

    /** Pede para entrar em um grupo; o admin decide. */
    void pedirEntrada(String token, String grupo) throws RemoteException, ChatException;

    /** Admin aceita ou recusa um pedido de entrada. */
    void responderPedidoEntrada(String token, String grupo, String solicitante, boolean aceitar)
            throws RemoteException, ChatException;

    /** Pedidos de entrada pendentes (só para o admin). */
    List<PedidoEntrada> listarPedidosEntrada(String token, String grupo)
            throws RemoteException, ChatException;

    /** Envia uma mensagem ao grupo. */
    void enviarGrupo(String token, String grupo, String texto)
            throws RemoteException, ChatException;

    /** Histórico do grupo (para quem saiu ou foi excluído, até o momento da saída). */
    List<Mensagem> historicoGrupo(String token, String grupo)
            throws RemoteException, ChatException;

    // -------------------------------------------- administração e participação

    /** Admin adiciona um usuário ao grupo. */
    void adicionarMembro(String token, String grupo, String usuario)
            throws RemoteException, ChatException;

    /** Admin exclui um membro do grupo. */
    void excluirMembro(String token, String grupo, String usuario)
            throws RemoteException, ChatException;

    /** Sai do grupo; o sucessor só é usado se quem sai é o admin e a regra é ESCOLHER_MEMBRO. */
    void sairGrupo(String token, String grupo, String sucessor)
            throws RemoteException, ChatException;

    /** "Excluir grupo": o grupo some só da lista de quem pediu; só é permitido depois de sair. */
    void excluirGrupo(String token, String grupo) throws RemoteException, ChatException;
}
