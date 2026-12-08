package whatsut.servidor.usuarios;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import whatsut.comum.ChatException;
import whatsut.comum.ClienteCallback;
import whatsut.comum.dto.UsuarioInfo;
import whatsut.servidor.eventos.OuvinteServidor;
import whatsut.servidor.modelo.Usuario;
import whatsut.servidor.notificacao.Notificador;
import whatsut.servidor.seguranca.ChavesRSA;
import whatsut.servidor.seguranca.HashSenha;

/** Cadastro, login e status (online/offline) dos usuários. */
public class GerenciadorUsuarios {

    // Chave em minúsculas ("Ana" e "ana" são o mesmo nome); o TreeMap mantém a ordem alfabética.
    private final Map<String, Usuario> usuariosPorNome = new TreeMap<>();
    private final ChavesRSA chaves;
    private final GerenciadorSessoes sessoes;
    private final Notificador notificador;
    private final OuvinteServidor ouvinte;

    public GerenciadorUsuarios(ChavesRSA chaves, GerenciadorSessoes sessoes, Notificador notificador,
                               OuvinteServidor ouvinte) {
        this.chaves = chaves;
        this.sessoes = sessoes;
        this.notificador = notificador;
        this.ouvinte = ouvinte;
    }

    /** Cadastra o usuário e já o deixa logado; devolve o token. */
    public synchronized String cadastrar(String nome, byte[] senhaCifrada, ClienteCallback callback)
            throws ChatException {
        String nomeLimpo = nome.trim();
        if (nomeLimpo.isEmpty()) {
            throw new ChatException("Informe um nome.");
        }
        if (usuariosPorNome.containsKey(chave(nomeLimpo))) {
            throw new ChatException("Esse nome já está em uso.");
        }
        String senha = chaves.decifrar(senhaCifrada);
        if (senha.isEmpty()) {
            throw new ChatException("Informe uma senha.");
        }
        byte[] salt = HashSenha.gerarSalt();
        Usuario usuario = new Usuario(nomeLimpo, HashSenha.calcularHash(senha, salt), salt);
        usuariosPorNome.put(chave(nomeLimpo), usuario);
        ouvinte.registrarLog(nomeLimpo + " se cadastrou");
        return entrar(usuario, callback);
    }

    /** Uma conta só fica online em um lugar; uma sessão antiga que não responde é descartada. */
    public String login(String nome, byte[] senhaCifrada, ClienteCallback callback) throws ChatException {
        ClienteCallback sessaoAntiga = conferirCredenciais(nome, senhaCifrada);
        // O ping é uma chamada de rede: fica fora do lock para não travar o servidor enquanto espera.
        if (sessaoAntiga != null && notificador.estaVivo(sessaoAntiga)) {
            throw new ChatException("Este usuário já está online em outra máquina.");
        }
        return concluirLogin(nome, sessaoAntiga, callback);
    }

    /** Encerra a sessão do token; o usuário fica offline. */
    public synchronized void logout(String token) {
        String nome = sessoes.encerrarSessao(token);
        if (nome == null) {
            return;
        }
        usuariosPorNome.get(chave(nome)).desconectar();
        ouvinte.registrarLog(nome + " saiu");
        avisarMudancaDeUsuarios();
    }

    /** Chamado pelo Notificador quando um callback não responde. */
    public synchronized void marcarOffline(String nome, ClienteCallback callbackQueFalhou) {
        Usuario usuario = usuariosPorNome.get(chave(nome));
        // Se a pessoa já entrou de novo, a falha é da sessão antiga e não muda nada.
        if (usuario.getCallback() != callbackQueFalhou) {
            return;
        }
        usuario.desconectar();
        sessoes.encerrarSessoesDe(nome);
        ouvinte.registrarLog(nome + " caiu (sem resposta)");
        avisarMudancaDeUsuarios();
    }

    /** Bloqueia a conta: a pessoa sai do ar, some da lista dos clientes e não consegue mais entrar. */
    public synchronized void banir(String nome) {
        Usuario usuario = usuariosPorNome.get(chave(nome));
        usuario.banir();
        usuario.desconectar();
        sessoes.encerrarSessoesDe(usuario.getNome());
        avisarMudancaDeUsuarios();
    }

    public synchronized void desbanir(String nome) {
        usuariosPorNome.get(chave(nome)).desbanir();
        avisarMudancaDeUsuarios();
    }

    /** Usuários que os clientes podem ver (não banidos), em ordem alfabética. */
    public synchronized List<UsuarioInfo> listarUsuarios() {
        List<UsuarioInfo> ativos = new ArrayList<>();
        for (Usuario usuario : usuariosPorNome.values()) {
            if (!usuario.isBanido()) {
                ativos.add(new UsuarioInfo(usuario.getNome(), usuario.isOnline()));
            }
        }
        return ativos;
    }

    /** Nome como foi cadastrado (ex.: "ana" devolve "Ana"); erro se o usuário não existe. */
    public synchronized String nomeOficial(String nome) throws ChatException {
        Usuario usuario = usuariosPorNome.get(chave(nome));
        if (usuario == null) {
            throw new ChatException("Usuário " + nome + " não encontrado.");
        }
        return usuario.getNome();
    }

    public synchronized boolean isBanido(String nome) {
        return usuariosPorNome.get(chave(nome)).isBanido();
    }

    /** Stub do callback de quem está online; null se a pessoa está offline. */
    public synchronized ClienteCallback callbackDe(String nome) {
        return usuariosPorNome.get(chave(nome)).getCallback();
    }

    /** Nome e stub do callback de cada usuário online (cópia, para ser usada fora do lock). */
    public synchronized Map<String, ClienteCallback> callbacksOnline() {
        Map<String, ClienteCallback> online = new LinkedHashMap<>();
        for (Usuario usuario : usuariosPorNome.values()) {
            if (usuario.isOnline()) {
                online.put(usuario.getNome(), usuario.getCallback());
            }
        }
        return online;
    }

    /** Confere nome, senha e banimento; devolve o callback da sessão atual (null se offline). */
    private synchronized ClienteCallback conferirCredenciais(String nome, byte[] senhaCifrada)
            throws ChatException {
        Usuario usuario = usuariosPorNome.get(chave(nome));
        // Mesma mensagem para nome e senha errados, para não revelar quais nomes existem.
        if (usuario == null
                || !HashSenha.conferir(chaves.decifrar(senhaCifrada), usuario.getSalt(), usuario.getHashSenha())) {
            throw new ChatException("Usuário ou senha incorretos.");
        }
        if (usuario.isBanido()) {
            throw new ChatException("Você foi banido do WhatsUT.");
        }
        return usuario.getCallback();
    }

    private synchronized String concluirLogin(String nome, ClienteCallback sessaoAntiga, ClienteCallback callback)
            throws ChatException {
        Usuario usuario = usuariosPorNome.get(chave(nome));
        // Durante o ping, outro login da mesma conta pode ter acontecido.
        if (usuario.getCallback() != sessaoAntiga) {
            throw new ChatException("Este usuário já está online em outra máquina.");
        }
        sessoes.encerrarSessoesDe(usuario.getNome());
        return entrar(usuario, callback);
    }

    private String entrar(Usuario usuario, ClienteCallback callback) {
        usuario.conectar(callback);
        ouvinte.registrarLog(usuario.getNome() + " entrou");
        avisarMudancaDeUsuarios();
        return sessoes.criarSessao(usuario.getNome());
    }

    /** Envia a lista nova a todos os online e à tela do servidor. */
    private void avisarMudancaDeUsuarios() {
        List<UsuarioInfo> ativos = listarUsuarios();
        List<String> banidos = new ArrayList<>();
        for (Usuario usuario : usuariosPorNome.values()) {
            if (usuario.isOnline()) {
                notificador.notificar(usuario.getNome(), usuario.getCallback(),
                        callback -> callback.usuariosAtualizados(ativos));
            }
            if (usuario.isBanido()) {
                banidos.add(usuario.getNome());
            }
        }
        ouvinte.usuariosAtualizados(ativos, banidos);
    }

    private static String chave(String nome) {
        return nome.trim().toLowerCase();
    }
}
