package servidor;

import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.security.KeyPair;
import java.security.PublicKey;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

import comum.*;
import comunicacao.*;

// Objeto remoto do servidor: atende os pedidos dos clientes, guarda tudo em memória e avisa os clientes por callback.
public class ServicoChatImpl extends UnicastRemoteObject implements ServicoChat {

    // UnicastRemoteObject é Serializable, mas este objeto nunca viaja: quem viaja pela rede é o stub dele.
    private static final long serialVersionUID = 1L;
    private static final long UM_MEGABYTE = 1024 * 1024;
    private static final DateTimeFormatter FORMATO_HORA = DateTimeFormatter.ofPattern("HH:mm");

    private final TelaServidor tela;
    private final KeyPair chavesRsa = Criptografia.gerarChaves();
    private final Random geradorAleatorio = new Random();
    // As chaves dos mapas ficam em minúsculas: "Ana" e "ana" são o mesmo nome.
    private final Map<String, Usuario> usuariosPorNome = new TreeMap<>();
    private final Map<String, Usuario> usuariosPorToken = new HashMap<>();
    private final Map<String, Grupo> gruposPorNome = new TreeMap<>();
    private final Map<String, List<Mensagem>> conversasPrivadas = new HashMap<>();
    private final List<PedidoBanimento> pedidosBanimento = new ArrayList<>();
    private final FilaDeAvisos filaDeAvisos = new FilaDeAvisos(this);
    private long limiteArquivoBytes = 5 * UM_MEGABYTE;

    // Cria-se o serviço; o super() do UnicastRemoteObject exporta o objeto para receber chamadas pela rede.
    public ServicoChatImpl(TelaServidor tela) throws RemoteException {
        super();
        this.tela = tela;
    }

    // Entrega-se a chave pública RSA para o cliente cifrar a senha.
    @Override
    public synchronized PublicKey obterChavePublica() throws RemoteException {
        return chavesRsa.getPublic();
    }

    // Cadastra-se o usuário guardando só o salt e o hash da senha.
    @Override
    public synchronized void cadastrar(String nome, byte[] senhaCifrada) throws RemoteException, ChatException {
        String nomeLimpo = nome.trim();
        exigirTexto(nomeLimpo, "Informe um nome.");
        if (usuariosPorNome.containsKey(chave(nomeLimpo))) {
            throw new ChatException("Esse nome já está em uso.");
        }
        String senha = Criptografia.decifrar(senhaCifrada, chavesRsa.getPrivate());
        exigirTexto(senha, "Informe uma senha.");
        byte[] salt = Criptografia.gerarSalt();
        usuariosPorNome.put(chave(nomeLimpo), new Usuario(nomeLimpo, salt, Criptografia.calcularHash(senha, salt)));
        tela.registrarLog(nomeLimpo + " se cadastrou.");
        avisarListaDeUsuarios();
    }

    // Confere-se a senha, abre-se a sessão e devolve-se o token que identifica o usuário nas próximas chamadas.
    @Override
    public synchronized String login(String nome, byte[] senhaCifrada, ClienteCallback callback)
            throws RemoteException, ChatException {
        Usuario usuario = conferirSenha(nome, senhaCifrada);
        if (usuario.isBanido()) {
            throw new ChatException("Você foi banido do WhatsUT.");
        }
        if (sessaoAntigaResponde(usuario)) {
            throw new ChatException(usuario.getNome() + " já está online em outra máquina.");
        }
        encerrarSessoes(usuario);
        usuario.setCallback(callback);
        String token = UUID.randomUUID().toString();
        usuariosPorToken.put(token, usuario);
        tela.registrarLog(usuario.getNome() + " entrou.");
        avisarListaDeUsuarios();
        avisarListaDeGrupos();
        return token;
    }

    // Fecha-se a sessão do token: o usuário fica offline.
    @Override
    public synchronized void logout(String token) throws RemoteException {
        Usuario usuario = usuariosPorToken.get(token);
        if (usuario != null) {
            desconectar(usuario, usuario.getNome() + " saiu.");
        }
    }

    // Envia-se a mensagem privada ao destinatário.
    @Override
    public synchronized void enviarPrivado(String token, String destinatario, String texto)
            throws RemoteException, ChatException {
        Usuario remetente = usuarioDoToken(token);
        Usuario destino = buscarDestinatario(remetente, destinatario);
        exigirTexto(texto, "Digite uma mensagem.");
        entregarPrivado(remetente, destino, texto.trim());
    }

    // Devolve-se o histórico da conversa entre quem chama e o outro usuário.
    @Override
    public synchronized List<Mensagem> historicoPrivado(String token, String outroUsuario)
            throws RemoteException, ChatException {
        Usuario usuario = usuarioDoToken(token);
        Usuario outro = buscarUsuario(outroUsuario);
        // Envia-se uma cópia porque a serialização acontece depois que o lock foi liberado.
        return new ArrayList<>(conversaEntre(usuario.getNome(), outro.getNome()));
    }

    // Confere-se o tamanho e se o destinatário está online; ele recebe o arquivo por callback.
    @Override
    public synchronized void enviarArquivo(String token, String destinatario, String nomeArquivo, byte[] conteudo)
            throws RemoteException, ChatException {
        Usuario remetente = usuarioDoToken(token);
        Usuario destino = buscarDestinatario(remetente, destinatario);
        if (conteudo.length > limiteArquivoBytes) {
            throw new ChatException("Arquivo maior que o limite de " + limiteArquivoBytes / UM_MEGABYTE + " MB.");
        }
        if (!destino.isOnline()) {
            throw new ChatException(destino.getNome() + " está offline; arquivos só podem ser enviados a quem está online.");
        }
        avisar(destino, cliente -> cliente.receberArquivo(remetente.getNome(), nomeArquivo, conteudo));
        entregarPrivado(remetente, destino, "arquivo recebido: " + nomeArquivo);
    }

    // Guarda-se a mensagem na conversa dos dois e entrega-se a ambos por callback.
    private void entregarPrivado(Usuario remetente, Usuario destino, String texto) {
        Mensagem mensagem = new Mensagem(remetente.getNome(), destino.getNome(), texto, horaAtual(), false);
        conversaEntre(remetente.getNome(), destino.getNome()).add(mensagem);
        avisar(remetente, cliente -> cliente.receberMensagem(mensagem));
        avisar(destino, cliente -> cliente.receberMensagem(mensagem));
        tela.registrarLog(remetente.getNome() + " → " + destino.getNome() + ": " + texto);
    }

    // Encontra-se a conversa dos dois; a chave é a mesma para "Ana|Bruno" e "Bruno|Ana".
    private List<Mensagem> conversaEntre(String primeiroNome, String segundoNome) {
        String chaveDaConversa = primeiroNome.compareTo(segundoNome) < 0
                ? primeiroNome + "|" + segundoNome
                : segundoNome + "|" + primeiroNome;
        return conversasPrivadas.computeIfAbsent(chaveDaConversa, chaveNova -> new ArrayList<>());
    }

    // Cria-se o grupo e o criador vira admin.
    @Override
    public synchronized void criarGrupo(String token, String nomeGrupo, RegraSucessao regra)
            throws RemoteException, ChatException {
        Usuario criador = usuarioDoToken(token);
        String nomeLimpo = nomeGrupo.trim();
        exigirTexto(nomeLimpo, "Informe o nome do grupo.");
        if (regra == null) {
            throw new ChatException("Escolha a regra de sucessão do admin.");
        }
        if (gruposPorNome.containsKey(chave(nomeLimpo))) {
            throw new ChatException("Já existe um grupo com esse nome.");
        }
        gruposPorNome.put(chave(nomeLimpo), new Grupo(nomeLimpo, regra, criador.getNome()));
        tela.registrarLog(criador.getNome() + " criou o grupo " + nomeLimpo + " (" + regra + ").");
        avisarListaDeGrupos();
    }

    // Registra-se o pedido de entrada e avisa-se o admin do grupo por callback.
    @Override
    public synchronized void pedirEntrada(String token, String nomeGrupo) throws RemoteException, ChatException {
        String nome = usuarioDoToken(token).getNome();
        Grupo grupo = buscarGrupo(nomeGrupo);
        if (grupo.getMembros().contains(nome)) {
            throw new ChatException("Você já participa deste grupo.");
        }
        if (grupo.getBanidos().contains(nome)) {
            throw new ChatException("Você foi banido deste grupo pelo admin.");
        }
        if (grupo.getPedidos().contains(nome)) {
            throw new ChatException("Seu pedido já está com o admin.");
        }
        grupo.getPedidos().add(nome);
        avisarPorNome(grupo.getNomeAdmin(), cliente -> cliente.novoPedidoEntrada(grupo.getNome(), nome));
        tela.registrarLog(nome + " pediu para entrar em " + grupo.getNome() + ".");
        avisarListaDeGrupos();
    }

    // O admin aceita ou recusa o pedido, e quem pediu é avisado do resultado.
    @Override
    public synchronized void responderPedido(String token, String nomeGrupo, String solicitante, boolean aceitar)
            throws RemoteException, ChatException {
        Grupo grupo = buscarGrupoComoAdmin(usuarioDoToken(token), nomeGrupo);
        String nomeSolicitante = buscarUsuario(solicitante).getNome();
        if (!grupo.getPedidos().remove(nomeSolicitante)) {
            throw new ChatException("Esse pedido não existe mais.");
        }
        if (aceitar) {
            grupo.getMembros().add(nomeSolicitante);
        }
        String resultado = aceitar ? "aceito" : "recusado";
        avisarTexto(nomeSolicitante, "Seu pedido para entrar em " + grupo.getNome() + " foi " + resultado + ".");
        tela.registrarLog("Pedido de " + nomeSolicitante + " para " + grupo.getNome() + ": " + resultado + ".");
        avisarListaDeGrupos();
    }

    // Guarda-se a mensagem no histórico do grupo e envia-se a todos os membros que estão online.
    @Override
    public synchronized void enviarGrupo(String token, String nomeGrupo, String texto)
            throws RemoteException, ChatException {
        Usuario remetente = usuarioDoToken(token);
        Grupo grupo = buscarGrupoComoMembro(remetente, nomeGrupo);
        exigirTexto(texto, "Digite uma mensagem.");
        Mensagem mensagem = new Mensagem(remetente.getNome(), grupo.getNome(), texto.trim(), horaAtual(), true);
        grupo.getHistorico().add(mensagem);
        for (String membro : grupo.getMembros()) {
            avisarPorNome(membro, cliente -> cliente.receberMensagem(mensagem));
        }
        tela.registrarLog(remetente.getNome() + " → " + grupo.getNome() + ": " + mensagem.getTexto());
    }

    // Devolve-se o histórico do grupo a quem é membro.
    @Override
    public synchronized List<Mensagem> historicoGrupo(String token, String nomeGrupo)
            throws RemoteException, ChatException {
        Grupo grupo = buscarGrupoComoMembro(usuarioDoToken(token), nomeGrupo);
        // Envia-se uma cópia porque a serialização acontece depois que o lock foi liberado.
        return new ArrayList<>(grupo.getHistorico());
    }

    // O membro sai do grupo; se era o admin, aplica-se a regra de sucessão.
    @Override
    public synchronized void sairGrupo(String token, String nomeGrupo) throws RemoteException, ChatException {
        Usuario usuario = usuarioDoToken(token);
        Grupo grupo = buscarGrupoComoMembro(usuario, nomeGrupo);
        tela.registrarLog(usuario.getNome() + " saiu do grupo " + grupo.getNome() + ".");
        removerDoGrupo(grupo, usuario.getNome());
        avisarListaDeGrupos();
    }

    // O admin bane um membro: ele sai do grupo, é avisado e não pode pedir entrada de novo.
    @Override
    public synchronized void banirDoGrupo(String token, String nomeGrupo, String nomeMembro)
            throws RemoteException, ChatException {
        Usuario admin = usuarioDoToken(token);
        Grupo grupo = buscarGrupoComoAdmin(admin, nomeGrupo);
        Usuario membro = buscarUsuario(nomeMembro);
        if (membro == admin) {
            throw new ChatException("O admin não pode banir a si mesmo; use \"Sair do grupo\".");
        }
        if (!grupo.getMembros().remove(membro.getNome())) {
            throw new ChatException(membro.getNome() + " não participa do grupo.");
        }
        grupo.getBanidos().add(membro.getNome());
        avisarTexto(membro.getNome(), "Você foi banido do grupo " + grupo.getNome() + " pelo admin.");
        tela.registrarLog(admin.getNome() + " baniu " + membro.getNome() + " do grupo " + grupo.getNome() + ".");
        avisarListaDeGrupos();
    }

    // Tira-se o usuário do grupo; se ele era o admin, a regra escolhida na criação decide o que acontece.
    private void removerDoGrupo(Grupo grupo, String nomeUsuario) {
        grupo.getMembros().remove(nomeUsuario);
        if (nomeUsuario.equals(grupo.getNomeAdmin())) {
            aplicarSucessao(grupo);
        }
    }

    // Escolhe-se o novo admin pela regra do grupo, ou elimina-se o grupo.
    private void aplicarSucessao(Grupo grupo) {
        List<String> membros = grupo.getMembros();
        if (membros.isEmpty() || grupo.getRegra() == RegraSucessao.ELIMINAR) {
            eliminarGrupo(grupo);
            return;
        }
        String novoAdmin = grupo.getRegra() == RegraSucessao.ALEATORIO
                ? membros.get(geradorAleatorio.nextInt(membros.size()))
                : membros.get(0);
        grupo.setNomeAdmin(novoAdmin);
        avisarTexto(novoAdmin, "Você agora é o admin do grupo " + grupo.getNome() + ".");
        tela.registrarLog(novoAdmin + " é o novo admin do grupo " + grupo.getNome() + ".");
    }

    // Elimina-se o grupo e avisam-se os membros que ainda estavam nele.
    private void eliminarGrupo(Grupo grupo) {
        gruposPorNome.remove(chave(grupo.getNome()));
        for (String membro : grupo.getMembros()) {
            avisarTexto(membro, "O grupo " + grupo.getNome() + " foi eliminado.");
        }
        tela.registrarLog("O grupo " + grupo.getNome() + " foi eliminado.");
    }

    // Registra-se o pedido de banimento para o operador decidir na tela do servidor.
    @Override
    public synchronized void pedirBanimento(String token, String nomeAlvo, String motivo)
            throws RemoteException, ChatException {
        Usuario solicitante = usuarioDoToken(token);
        Usuario alvo = buscarDestinatario(solicitante, nomeAlvo);
        exigirTexto(motivo, "Informe o motivo do pedido.");
        pedidosBanimento.add(new PedidoBanimento(solicitante.getNome(), alvo.getNome(), motivo.trim()));
        tela.registrarLog(solicitante.getNome() + " pediu o banimento de " + alvo.getNome() + ".");
        tela.atualizarPedidos(new ArrayList<>(pedidosBanimento));
    }

    // O operador aceita ou recusa o pedido de banimento (chamado pela tela, não pela rede).
    public synchronized void responderBanimento(PedidoBanimento pedido, boolean aceitar) {
        if (!pedidosBanimento.remove(pedido)) {
            return;
        }
        Usuario alvo = usuariosPorNome.get(chave(pedido.getAlvo()));
        if (aceitar && !alvo.isBanido()) {
            banirDaAplicacao(alvo, pedido.getMotivo());
        }
        String resultado = aceitar ? "aceito" : "recusado";
        avisarTexto(pedido.getSolicitante(), "Seu pedido de banimento de " + pedido.getAlvo() + " foi " + resultado + ".");
        tela.atualizarPedidos(new ArrayList<>(pedidosBanimento));
    }

    // Bane-se o usuário: ele é avisado, desconectado e removido de todos os grupos.
    private void banirDaAplicacao(Usuario alvo, String motivo) {
        alvo.banir();
        avisar(alvo, cliente -> cliente.banidoDaAplicacao(motivo));
        desconectar(alvo, alvo.getNome() + " foi banido do WhatsUT: " + motivo);
        // Percorre-se uma cópia porque um grupo pode ser eliminado (sair do mapa) durante o laço.
        for (Grupo grupo : new ArrayList<>(gruposPorNome.values())) {
            grupo.getPedidos().remove(alvo.getNome());
            removerDoGrupo(grupo, alvo.getNome());
        }
        avisarListaDeGrupos();
    }

    // Muda-se o limite de tamanho dos arquivos (chamado pela tela do servidor).
    public synchronized void definirLimiteArquivo(long bytes) {
        limiteArquivoBytes = bytes;
    }

    // Avisam-se os clientes de que o servidor vai parar e espera-se a fila de callbacks terminar.
    public void encerrar() {
        avisarEncerramento();
        // A espera fica fora do lock: um callback que falha precisa do lock para marcar o usuário offline.
        filaDeAvisos.esperarTerminar();
    }

    // Põe-se o aviso "servidor encerrando" na fila de cada usuário online e fecha-se a fila para novos avisos.
    private synchronized void avisarEncerramento() {
        for (Usuario usuario : usuariosPorNome.values()) {
            avisar(usuario, cliente -> cliente.servidorEncerrando());
        }
        filaDeAvisos.fechar();
    }

    // Descobre-se quem está chamando pelo token da sessão.
    private Usuario usuarioDoToken(String token) throws ChatException {
        Usuario usuario = usuariosPorToken.get(token);
        if (usuario == null) {
            throw new ChatException("Sessão inválida. Faça login novamente.");
        }
        return usuario;
    }

    // Procura-se o usuário e confere-se a senha; o erro é o mesmo nos dois casos para não revelar quem existe.
    private Usuario conferirSenha(String nome, byte[] senhaCifrada) throws ChatException {
        Usuario usuario = usuariosPorNome.get(chave(nome));
        String senha = Criptografia.decifrar(senhaCifrada, chavesRsa.getPrivate());
        if (usuario == null || !Criptografia.senhaConfere(senha, usuario.getSalt(), usuario.getHashSenha())) {
            throw new ChatException("Usuário ou senha incorretos.");
        }
        return usuario;
    }

    // Pergunta-se ao cliente antigo se ainda está vivo; é a única chamada ao cliente dentro do lock, porque o login precisa da resposta.
    private boolean sessaoAntigaResponde(Usuario usuario) {
        if (!usuario.isOnline()) {
            return false;
        }
        try {
            usuario.getCallback().ping();
            return true;
        } catch (RemoteException erro) {
            return false;
        }
    }

    // Apagam-se os tokens do usuário: as sessões antigas deixam de valer.
    private void encerrarSessoes(Usuario usuario) {
        usuariosPorToken.values().removeIf(dono -> dono == usuario);
    }

    // Desconecta-se o usuário: as sessões acabam, ele fica offline e todos recebem a lista nova.
    private void desconectar(Usuario usuario, String textoDoLog) {
        encerrarSessoes(usuario);
        usuario.setCallback(null);
        tela.registrarLog(textoDoLog);
        avisarListaDeUsuarios();
    }

    // Marca-se como offline quem não respondeu a um callback (chamado pela FilaDeAvisos, se ainda for a mesma sessão).
    synchronized void marcarOffline(Usuario usuario, ClienteCallback callbackQueFalhou) {
        if (usuario.getCallback() == callbackQueFalhou) {
            desconectar(usuario, usuario.getNome() + " caiu (não respondeu ao callback).");
        }
    }

    // Põe-se o callback do usuário na fila de avisos.
    private void avisar(Usuario usuario, FilaDeAvisos.AvisoAoCliente aviso) {
        filaDeAvisos.avisar(usuario, aviso);
    }

    // Avisa-se o usuário pelo nome (o nome já é o oficial, de alguém cadastrado).
    private void avisarPorNome(String nomeUsuario, FilaDeAvisos.AvisoAoCliente aviso) {
        avisar(usuariosPorNome.get(chave(nomeUsuario)), aviso);
    }

    // Envia-se um aviso em texto ao usuário.
    private void avisarTexto(String nomeUsuario, String texto) {
        avisarPorNome(nomeUsuario, cliente -> cliente.aviso(texto));
    }

    // Envia-se a lista de usuários (sem os banidos) a todos os online, e a lista completa à tela do servidor.
    private void avisarListaDeUsuarios() {
        // A lista é nova e montada aqui dentro do lock, então não muda enquanto a fila a serializa.
        List<UsuarioInfo> usuariosVisiveis = new ArrayList<>();
        List<String> linhasDaTela = new ArrayList<>();
        for (Usuario usuario : usuariosPorNome.values()) {
            if (!usuario.isBanido()) {
                usuariosVisiveis.add(new UsuarioInfo(usuario.getNome(), usuario.isOnline()));
            }
            linhasDaTela.add(usuario.getNome() + "  ·  " + usuario.getSituacao());
        }
        for (Usuario usuario : usuariosPorNome.values()) {
            avisar(usuario, cliente -> cliente.usuariosAtualizados(usuariosVisiveis));
        }
        tela.atualizarUsuarios(linhasDaTela);
    }

    // Envia-se a lista de grupos a todos os online.
    private void avisarListaDeGrupos() {
        List<GrupoInfo> grupos = new ArrayList<>();
        for (Grupo grupo : gruposPorNome.values()) {
            grupos.add(grupo.paraInfo());
        }
        for (Usuario usuario : usuariosPorNome.values()) {
            avisar(usuario, cliente -> cliente.gruposAtualizados(grupos));
        }
    }

    // Procura-se o usuário pelo nome, sem diferenciar maiúsculas de minúsculas.
    private Usuario buscarUsuario(String nome) throws ChatException {
        Usuario usuario = usuariosPorNome.get(chave(nome));
        if (usuario == null) {
            throw new ChatException("Usuário " + nome + " não encontrado.");
        }
        return usuario;
    }

    // Procura-se o destinatário e confere-se que não é o próprio remetente nem um banido.
    private Usuario buscarDestinatario(Usuario remetente, String nomeDestinatario) throws ChatException {
        Usuario destino = buscarUsuario(nomeDestinatario);
        if (destino == remetente) {
            throw new ChatException("Escolha outro usuário.");
        }
        if (destino.isBanido()) {
            throw new ChatException(destino.getNome() + " foi banido do WhatsUT.");
        }
        return destino;
    }

    // Procura-se o grupo pelo nome, sem diferenciar maiúsculas de minúsculas.
    private Grupo buscarGrupo(String nomeGrupo) throws ChatException {
        Grupo grupo = gruposPorNome.get(chave(nomeGrupo));
        if (grupo == null) {
            throw new ChatException("Grupo " + nomeGrupo + " não encontrado.");
        }
        return grupo;
    }

    // Procura-se o grupo e confere-se que quem chama é membro dele.
    private Grupo buscarGrupoComoMembro(Usuario usuario, String nomeGrupo) throws ChatException {
        Grupo grupo = buscarGrupo(nomeGrupo);
        if (!grupo.getMembros().contains(usuario.getNome())) {
            throw new ChatException("Você não participa do grupo " + grupo.getNome() + ".");
        }
        return grupo;
    }

    // Procura-se o grupo e confere-se que quem chama é o admin dele.
    private Grupo buscarGrupoComoAdmin(Usuario usuario, String nomeGrupo) throws ChatException {
        Grupo grupo = buscarGrupo(nomeGrupo);
        if (!grupo.getNomeAdmin().equals(usuario.getNome())) {
            throw new ChatException("Só o admin do grupo pode fazer isso.");
        }
        return grupo;
    }

    // Recusa-se texto vazio, com a mensagem de erro indicada.
    private static void exigirTexto(String texto, String mensagemDeErro) throws ChatException {
        if (texto == null || texto.isBlank()) {
            throw new ChatException(mensagemDeErro);
        }
    }

    // Transforma-se o nome em chave dos mapas: sem espaços nas pontas e em minúsculas.
    private static String chave(String nome) {
        return nome.trim().toLowerCase();
    }

    // Devolve-se a hora atual do servidor no formato HH:mm.
    private static String horaAtual() {
        return LocalTime.now().format(FORMATO_HORA);
    }
}
