package whatsut.servidor.rmi;

import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.security.PublicKey;
import java.util.List;

import whatsut.comum.ChatException;
import whatsut.comum.ClienteCallback;
import whatsut.comum.ServicoChat;
import whatsut.comum.dto.Arquivo;
import whatsut.comum.dto.ConversaPrivadaInfo;
import whatsut.comum.dto.GrupoInfo;
import whatsut.comum.dto.Mensagem;
import whatsut.comum.dto.PedidoEntrada;
import whatsut.comum.dto.RegraSucessao;
import whatsut.comum.dto.UsuarioInfo;
import whatsut.servidor.grupos.GerenciadorGrupos;
import whatsut.servidor.privado.GerenciadorPrivado;
import whatsut.servidor.seguranca.ChavesRSA;
import whatsut.servidor.usuarios.GerenciadorBanimentos;
import whatsut.servidor.usuarios.GerenciadorSessoes;
import whatsut.servidor.usuarios.GerenciadorUsuarios;

/**
 * Objeto remoto do servidor. Ao ser criado, o UnicastRemoteObject o exporta: ele passa a
 * aceitar chamadas de outras JVMs, cada uma atendida numa thread do RMI.
 * Cada método descobre quem chama pelo token e repassa ao gerenciador certo.
 */
public class ServicoChatImpl extends UnicastRemoteObject implements ServicoChat {

    // UnicastRemoteObject é Serializable, mas este objeto nunca viaja: quem viaja é o stub.
    private static final long serialVersionUID = 1L;

    private final transient ChavesRSA chaves;
    private final transient GerenciadorSessoes sessoes;
    private final transient GerenciadorUsuarios usuarios;
    private final transient GerenciadorPrivado privado;
    private final transient GerenciadorGrupos grupos;
    private final transient GerenciadorBanimentos banimentos;

    public ServicoChatImpl(ChavesRSA chaves, GerenciadorSessoes sessoes, GerenciadorUsuarios usuarios,
                           GerenciadorPrivado privado, GerenciadorGrupos grupos, GerenciadorBanimentos banimentos)
            throws RemoteException {
        this.chaves = chaves;
        this.sessoes = sessoes;
        this.usuarios = usuarios;
        this.privado = privado;
        this.grupos = grupos;
        this.banimentos = banimentos;
    }

    // ---------------------------------------------------------------- entrada

    @Override
    public PublicKey obterChavePublica() {
        return chaves.getChavePublica();
    }

    @Override
    public String cadastrar(String nome, byte[] senhaCifrada, ClienteCallback callback) throws ChatException {
        return usuarios.cadastrar(nome, senhaCifrada, callback);
    }

    @Override
    public String login(String nome, byte[] senhaCifrada, ClienteCallback callback) throws ChatException {
        return usuarios.login(nome, senhaCifrada, callback);
    }

    @Override
    public void logout(String token) {
        usuarios.logout(token);
    }

    // --------------------------------------------------------------- usuários

    @Override
    public List<UsuarioInfo> listarUsuarios(String token) throws ChatException {
        usuarioDo(token);
        return usuarios.listarUsuarios();
    }

    @Override
    public void pedirBanimento(String token, String alvo, String motivo) throws ChatException {
        banimentos.pedirBanimento(usuarioDo(token), alvo, motivo);
    }

    // ----------------------------------------------------------- chat privado

    @Override
    public void enviarPrivado(String token, String destinatario, String texto) throws ChatException {
        privado.enviarPrivado(usuarioDo(token), destinatario, texto);
    }

    @Override
    public void enviarArquivo(String token, String destinatario, Arquivo arquivo) throws ChatException {
        privado.enviarArquivo(usuarioDo(token), destinatario, arquivo);
    }

    @Override
    public List<Mensagem> historicoPrivado(String token, String outroUsuario) throws ChatException {
        return privado.historicoPrivado(usuarioDo(token), outroUsuario);
    }

    @Override
    public List<ConversaPrivadaInfo> listarConversasPrivadas(String token) throws ChatException {
        return privado.listarConversasPrivadas(usuarioDo(token));
    }

    @Override
    public Arquivo baixarArquivo(String token, String idArquivo) throws ChatException {
        return privado.baixarArquivo(usuarioDo(token), idArquivo);
    }

    // ----------------------------------------------------------------- grupos

    @Override
    public void criarGrupo(String token, String grupo, RegraSucessao regra) throws ChatException {
        grupos.criarGrupo(usuarioDo(token), grupo, regra);
    }

    @Override
    public List<GrupoInfo> listarGrupos(String token) throws ChatException {
        return grupos.listarGrupos(usuarioDo(token));
    }

    @Override
    public void pedirEntrada(String token, String grupo) throws ChatException {
        grupos.pedirEntrada(usuarioDo(token), grupo);
    }

    @Override
    public void responderPedidoEntrada(String token, String grupo, String solicitante, boolean aceitar)
            throws ChatException {
        grupos.responderPedidoEntrada(usuarioDo(token), grupo, solicitante, aceitar);
    }

    @Override
    public List<PedidoEntrada> listarPedidosEntrada(String token, String grupo) throws ChatException {
        return grupos.listarPedidosEntrada(usuarioDo(token), grupo);
    }

    @Override
    public void enviarGrupo(String token, String grupo, String texto) throws ChatException {
        grupos.enviarGrupo(usuarioDo(token), grupo, texto);
    }

    @Override
    public List<Mensagem> historicoGrupo(String token, String grupo) throws ChatException {
        return grupos.historicoGrupo(usuarioDo(token), grupo);
    }

    // -------------------------------------------- administração e participação

    @Override
    public void adicionarMembro(String token, String grupo, String usuario) throws ChatException {
        grupos.adicionarMembro(usuarioDo(token), grupo, usuario);
    }

    @Override
    public void excluirMembro(String token, String grupo, String usuario) throws ChatException {
        grupos.excluirMembro(usuarioDo(token), grupo, usuario);
    }

    @Override
    public void sairGrupo(String token, String grupo, String sucessor) throws ChatException {
        grupos.sairGrupo(usuarioDo(token), grupo, sucessor);
    }

    @Override
    public void excluirGrupo(String token, String grupo) throws ChatException {
        grupos.excluirGrupo(usuarioDo(token), grupo);
    }

    /** O servidor sabe quem está chamando pelo token, e não por um nome enviado pelo cliente. */
    private String usuarioDo(String token) throws ChatException {
        return sessoes.usuarioDoToken(token);
    }
}
