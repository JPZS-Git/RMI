package whatsut.servidor.grupos;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import whatsut.comum.ChatException;
import whatsut.comum.ClienteCallback;
import whatsut.comum.dto.GrupoInfo;
import whatsut.comum.dto.Mensagem;
import whatsut.comum.dto.PedidoEntrada;
import whatsut.comum.dto.RegraSucessao;
import whatsut.servidor.eventos.OuvinteServidor;
import whatsut.servidor.modelo.Grupo;
import whatsut.servidor.notificacao.Notificador;
import whatsut.servidor.usuarios.GerenciadorUsuarios;

/**
 * Grupos: criação, mensagens, entrada, exclusão, saída e sucessão do admin.
 * Ordem dos locks: este gerenciador chama o GerenciadorUsuarios, nunca o contrário.
 */
public class GerenciadorGrupos {

    // Chave em minúsculas ("Turma" e "turma" são o mesmo grupo); o TreeMap mantém a ordem alfabética.
    private final Map<String, Grupo> gruposPorNome = new TreeMap<>();
    private final GerenciadorPedidos pedidos = new GerenciadorPedidos();
    private final GerenciadorUsuarios usuarios;
    private final Notificador notificador;
    private final OuvinteServidor ouvinte;

    public GerenciadorGrupos(GerenciadorUsuarios usuarios, Notificador notificador, OuvinteServidor ouvinte) {
        this.usuarios = usuarios;
        this.notificador = notificador;
        this.ouvinte = ouvinte;
    }

    // ------------------------------------------------------- criação e consulta

    public synchronized void criarGrupo(String criador, String nome, RegraSucessao regra) throws ChatException {
        String nomeLimpo = nome.trim();
        if (nomeLimpo.isEmpty()) {
            throw new ChatException("Informe o nome do grupo.");
        }
        if (regra == null) {
            throw new ChatException("Escolha a regra de sucessão do admin.");
        }
        if (gruposPorNome.containsKey(chave(nomeLimpo))) {
            throw new ChatException("Já existe um grupo com esse nome.");
        }
        Grupo grupo = new Grupo(nomeLimpo, regra, criador);
        gruposPorNome.put(chave(nomeLimpo), grupo);
        registrarAviso(grupo, criador + " criou o grupo");
        avisarMudanca(grupo);
    }

    /** Grupos da lista pública e os eliminados de que o usuário participou. */
    public synchronized List<GrupoInfo> listarGrupos(String usuario) {
        List<GrupoInfo> visiveis = new ArrayList<>();
        for (Grupo grupo : gruposPorNome.values()) {
            boolean aparece = !grupo.isEliminado() || grupo.podeVer(usuario);
            if (aparece && !grupo.isOcultoPara(usuario)) {
                visiveis.add(retratoPara(grupo, usuario));
            }
        }
        return visiveis;
    }

    public synchronized List<Mensagem> historicoGrupo(String usuario, String nomeGrupo) throws ChatException {
        Grupo grupo = buscar(nomeGrupo);
        if (!grupo.podeVer(usuario)) {
            throw new ChatException("Você não participa do grupo " + grupo.getNome() + ".");
        }
        grupo.marcarComoLida(usuario); // abriu o grupo: deixa de ser "nova mensagem"
        return grupo.historicoVisivelPara(usuario);
    }

    // --------------------------------------------------------------- mensagens

    public synchronized void enviarGrupo(String remetente, String nomeGrupo, String texto) throws ChatException {
        if (texto.isBlank()) {
            throw new ChatException("Digite uma mensagem.");
        }
        Grupo grupo = buscar(nomeGrupo);
        PermissoesGrupo.exigirAtivo(grupo);
        PermissoesGrupo.exigirMembro(grupo, remetente);
        Mensagem mensagem = new Mensagem(Mensagem.Tipo.GRUPO, remetente, grupo.getNome(), texto,
                LocalDateTime.now(), null);
        grupo.adicionarMensagem(mensagem);
        entregarAosMembros(grupo, mensagem);
        ouvinte.registrarLog(remetente + " → " + grupo.getNome() + ": " + texto);
    }

    // ------------------------------------------------------------------ entrada

    public synchronized void pedirEntrada(String usuario, String nomeGrupo) throws ChatException {
        Grupo grupo = buscar(nomeGrupo);
        PermissoesGrupo.exigirAtivo(grupo);
        if (grupo.isMembro(usuario)) {
            throw new ChatException("Você já participa deste grupo.");
        }
        if (grupo.isExcluido(usuario)) {
            throw new ChatException("Você foi excluído deste grupo; só o admin pode adicioná-lo de volta.");
        }
        if (pedidos.temPedido(grupo.getNome(), usuario)) {
            throw new ChatException("Seu pedido já está aguardando o admin.");
        }
        pedidos.adicionarPedido(grupo.getNome(), usuario);
        PedidoEntrada pedido = new PedidoEntrada(grupo.getNome(), usuario);
        notificar(grupo.getAdmin(), callback -> callback.novoPedidoEntrada(pedido));
        ouvinte.registrarLog(usuario + " pediu para entrar em " + grupo.getNome());
        avisarMudanca(grupo);
    }

    public synchronized void responderPedidoEntrada(String admin, String nomeGrupo, String solicitante,
                                                    boolean aceitar) throws ChatException {
        Grupo grupo = buscar(nomeGrupo);
        PermissoesGrupo.exigirAdmin(grupo, admin);
        if (!pedidos.removerPedido(grupo.getNome(), solicitante)) {
            throw new ChatException("Esse pedido não existe mais.");
        }
        if (aceitar) {
            grupo.adicionarMembro(solicitante);
            registrarAviso(grupo, solicitante + " entrou no grupo");
        }
        avisar(solicitante, "Seu pedido para entrar em " + grupo.getNome() + " foi " + (aceitar ? "aceito." : "recusado."));
        avisarMudanca(grupo);
    }

    public synchronized List<PedidoEntrada> listarPedidosEntrada(String admin, String nomeGrupo)
            throws ChatException {
        Grupo grupo = buscar(nomeGrupo);
        PermissoesGrupo.exigirAdmin(grupo, admin);
        return pedidos.pedidosDoGrupo(grupo.getNome());
    }

    // ------------------------------------------------------------ administração

    public synchronized void adicionarMembro(String admin, String nomeGrupo, String usuario) throws ChatException {
        Grupo grupo = buscar(nomeGrupo);
        PermissoesGrupo.exigirAdmin(grupo, admin);
        String novoMembro = usuarios.nomeOficial(usuario);
        if (usuarios.isBanido(novoMembro)) {
            throw new ChatException(novoMembro + " está banido.");
        }
        if (grupo.isMembro(novoMembro)) {
            throw new ChatException(novoMembro + " já participa do grupo.");
        }
        pedidos.removerPedido(grupo.getNome(), novoMembro);
        grupo.adicionarMembro(novoMembro);
        registrarAviso(grupo, novoMembro + " foi adicionado por " + admin);
        avisar(novoMembro, "Você foi adicionado ao grupo " + grupo.getNome() + ".");
        avisarMudanca(grupo);
    }

    public synchronized void excluirMembro(String admin, String nomeGrupo, String alvo) throws ChatException {
        Grupo grupo = buscar(nomeGrupo);
        PermissoesGrupo.exigirAdmin(grupo, admin);
        PermissoesGrupo.exigirMembroComum(grupo, alvo);
        removerDoGrupo(grupo, alvo, true, null);
        avisar(alvo, "Você foi excluído do grupo " + grupo.getNome() + ".");
    }

    // -------------------------------------------------------------------- saída

    /** O sucessor só é usado quando quem sai é o admin e a regra é ESCOLHER_MEMBRO. */
    public synchronized void sairGrupo(String usuario, String nomeGrupo, String sucessor) throws ChatException {
        Grupo grupo = buscar(nomeGrupo);
        PermissoesGrupo.exigirMembro(grupo, usuario);
        if (usuario.equals(grupo.getAdmin())) {
            exigirSucessorSeNecessario(grupo, usuario, sucessor);
        }
        removerDoGrupo(grupo, usuario, false, sucessor);
    }

    /** Só é permitido depois de sair: o grupo some da lista do próprio usuário. */
    public synchronized void excluirGrupo(String usuario, String nomeGrupo) throws ChatException {
        Grupo grupo = buscar(nomeGrupo);
        if (grupo.isMembro(usuario)) {
            throw new ChatException("Saia do grupo antes de excluí-lo.");
        }
        // A tela do cliente tira o grupo da lista ao receber a confirmação.
        grupo.ocultarPara(usuario);
    }

    // ---------------------------------------------------------------- banimento

    /** Banimento: a pessoa sai de todos os grupos como excluída (com sucessão onde era admin). */
    public synchronized void removerDeTodosOsGrupos(String usuario) {
        for (Grupo grupo : gruposPorNome.values()) {
            if (grupo.isMembro(usuario)) {
                removerDoGrupo(grupo, usuario, true, null);
            } else if (pedidos.removerPedido(grupo.getNome(), usuario)) {
                avisarMudanca(grupo);
            }
        }
    }

    /** Desbanimento: a pessoa volta sem nada; os grupos esquecem que ela participou ou foi excluída. */
    public synchronized void esquecerUsuario(String usuario) {
        for (Grupo grupo : gruposPorNome.values()) {
            grupo.esquecer(usuario);
        }
    }

    // ------------------------------------------------------------ regras internas

    /** Na regra "escolher um membro", o admin que sai precisa indicar alguém que fica no grupo. */
    private void exigirSucessorSeNecessario(Grupo grupo, String admin, String sucessor) throws ChatException {
        boolean sobramMembros = grupo.getMembros().size() > 1;
        if (grupo.getRegra() != RegraSucessao.ESCOLHER_MEMBRO || !sobramMembros) {
            return;
        }
        if (sucessor == null || sucessor.equals(admin) || !grupo.isMembro(sucessor)) {
            throw new ChatException("Escolha um membro do grupo para ser o novo admin.");
        }
    }

    /** Saída voluntária ou exclusão; se quem sai é o admin, aplica a sucessão. */
    private void removerDoGrupo(Grupo grupo, String usuario, boolean foiExcluido, String sucessorEscolhido) {
        boolean eraAdmin = usuario.equals(grupo.getAdmin());
        // O aviso vem antes da saída: quem sai ainda é membro, recebe o aviso e o vê no histórico.
        registrarAviso(grupo, usuario + (foiExcluido ? " foi excluído do grupo" : " saiu do grupo"));
        grupo.registrarSaida(usuario, foiExcluido);
        if (eraAdmin) {
            aplicarSucessao(grupo, sucessorEscolhido);
        }
        avisarMudanca(grupo);
    }

    private void aplicarSucessao(Grupo grupo, String sucessorEscolhido) {
        String novoAdmin = Sucessao.escolherNovoAdmin(grupo.getRegra(), grupo.getMembros(), sucessorEscolhido);
        if (novoAdmin == null) {
            grupo.eliminar();
            pedidos.cancelarPedidosDoGrupo(grupo.getNome());
            registrarAviso(grupo, "O grupo foi eliminado");
            return;
        }
        grupo.definirAdmin(novoAdmin);
        registrarAviso(grupo, novoAdmin + " agora é o admin");
        avisar(novoAdmin, "Você agora é o admin do grupo " + grupo.getNome() + ".");
    }

    /** Aviso automático no histórico do grupo (ex.: "Ana entrou no grupo"). */
    private void registrarAviso(Grupo grupo, String texto) {
        Mensagem aviso = new Mensagem(Mensagem.Tipo.AVISO, null, grupo.getNome(), texto, LocalDateTime.now(), null);
        grupo.adicionarMensagem(aviso);
        entregarAosMembros(grupo, aviso);
        ouvinte.registrarLog("[" + grupo.getNome() + "] " + texto);
    }

    private void entregarAosMembros(Grupo grupo, Mensagem mensagem) {
        for (String membro : grupo.getMembros()) {
            if (usuarios.callbackDe(membro) == null) {
                grupo.marcarMensagemNova(membro); // offline: aparece como "nova mensagem" no próximo login
            }
            notificar(membro, callback -> callback.receberMensagem(mensagem));
        }
    }

    /** Cada usuário online recebe o retrato do grupo do seu próprio ponto de vista. */
    private void avisarMudanca(Grupo grupo) {
        for (Map.Entry<String, ClienteCallback> online : usuarios.callbacksOnline().entrySet()) {
            if (grupo.isOcultoPara(online.getKey())) {
                continue; // excluiu o grupo da própria lista
            }
            // O retrato é montado aqui, dentro do lock; a thread do Notificador só o envia.
            GrupoInfo retrato = retratoPara(grupo, online.getKey());
            notificador.notificar(online.getKey(), online.getValue(), callback -> callback.grupoAtualizado(retrato));
        }
    }

    private GrupoInfo retratoPara(Grupo grupo, String usuario) {
        return new GrupoInfo(grupo.getNome(), grupo.getAdmin(), grupo.getRegra(), grupo.getMembros(),
                grupo.isEliminado(), situacaoDe(grupo, usuario), grupo.temMensagemNova(usuario));
    }

    private GrupoInfo.Situacao situacaoDe(Grupo grupo, String usuario) {
        if (grupo.isMembro(usuario)) {
            return GrupoInfo.Situacao.MEMBRO;
        }
        if (pedidos.temPedido(grupo.getNome(), usuario)) {
            return GrupoInfo.Situacao.PENDENTE;
        }
        if (grupo.podeVer(usuario)) {
            return grupo.isExcluido(usuario) ? GrupoInfo.Situacao.EXCLUIDO : GrupoInfo.Situacao.SAIU;
        }
        return GrupoInfo.Situacao.NAO_MEMBRO;
    }

    private void notificar(String usuario, Notificador.AcaoCallback acao) {
        ClienteCallback callbackDoUsuario = usuarios.callbackDe(usuario);
        if (callbackDoUsuario != null) {
            notificador.notificar(usuario, callbackDoUsuario, acao);
        }
    }

    private void avisar(String usuario, String texto) {
        notificar(usuario, callback -> callback.aviso(texto));
    }

    private Grupo buscar(String nomeGrupo) throws ChatException {
        Grupo grupo = gruposPorNome.get(chave(nomeGrupo));
        if (grupo == null) {
            throw new ChatException("Grupo " + nomeGrupo + " não encontrado.");
        }
        return grupo;
    }

    private static String chave(String nome) {
        return nome.trim().toLowerCase();
    }
}
