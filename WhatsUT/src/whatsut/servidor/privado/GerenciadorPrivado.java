package whatsut.servidor.privado;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import whatsut.comum.ChatException;
import whatsut.comum.ClienteCallback;
import whatsut.comum.dto.Arquivo;
import whatsut.comum.dto.ArquivoInfo;
import whatsut.comum.dto.ConversaPrivadaInfo;
import whatsut.comum.dto.Mensagem;
import whatsut.servidor.ConfiguracaoServidor;
import whatsut.servidor.eventos.OuvinteServidor;
import whatsut.servidor.modelo.ConversaPrivada;
import whatsut.servidor.notificacao.Notificador;
import whatsut.servidor.usuarios.GerenciadorUsuarios;

/**
 * Conversas entre duas pessoas: mensagens, arquivos, histórico e download.
 * Ordem dos locks: este gerenciador chama o GerenciadorUsuarios, nunca o contrário (evita deadlock).
 */
public class GerenciadorPrivado {

    private final Map<String, ConversaPrivada> conversas = new HashMap<>();
    private final GerenciadorUsuarios usuarios;
    private final Notificador notificador;
    private final OuvinteServidor ouvinte;
    private final ConfiguracaoServidor configuracao;

    public GerenciadorPrivado(GerenciadorUsuarios usuarios, Notificador notificador, OuvinteServidor ouvinte,
                              ConfiguracaoServidor configuracao) {
        this.usuarios = usuarios;
        this.notificador = notificador;
        this.ouvinte = ouvinte;
        this.configuracao = configuracao;
    }

    public synchronized void enviarPrivado(String remetente, String destinatario, String texto)
            throws ChatException {
        if (texto.isBlank()) {
            throw new ChatException("Digite uma mensagem.");
        }
        String destino = validarDestinatario(remetente, destinatario);
        Mensagem mensagem = new Mensagem(Mensagem.Tipo.PRIVADA, remetente, destino, texto,
                LocalDateTime.now(), null);
        ConversaPrivada conversa = conversaEntre(remetente, destino);
        conversa.adicionarMensagem(mensagem);
        marcarSeOffline(conversa, destino);
        // O remetente também recebe: a tela mostra a mensagem já confirmada, com o horário do servidor.
        entregar(remetente, mensagem);
        entregar(destino, mensagem);
        ouvinte.registrarLog(remetente + " → " + destino + ": " + texto);
    }

    public synchronized void enviarArquivo(String remetente, String destinatario, Arquivo arquivo)
            throws ChatException {
        long limite = configuracao.getLimiteArquivoBytes();
        if (arquivo.getTamanho() > limite) {
            throw new ChatException("Arquivo maior que o limite de " + ArquivoInfo.formatarTamanho(limite) + ".");
        }
        String destino = validarDestinatario(remetente, destinatario);
        String id = UUID.randomUUID().toString();
        ArquivoInfo descricao = new ArquivoInfo(id, arquivo.getNome(), arquivo.getTamanho());
        Mensagem mensagem = new Mensagem(Mensagem.Tipo.PRIVADA, remetente, destino, null,
                LocalDateTime.now(), descricao);
        ConversaPrivada conversa = conversaEntre(remetente, destino);
        conversa.adicionarMensagem(mensagem);
        conversa.guardarArquivo(id, arquivo);
        marcarSeOffline(conversa, destino);
        // O remetente já tem o arquivo: recebe só a descrição. O destinatário recebe o conteúdo.
        entregar(remetente, mensagem);
        ClienteCallback callbackDoDestino = usuarios.callbackDe(destino);
        if (callbackDoDestino != null) {
            notificador.notificar(destino, callbackDoDestino, callback -> callback.receberArquivo(mensagem, arquivo));
        }
        ouvinte.registrarLog(remetente + " → " + destino + ": [arquivo " + arquivo.getNome() + ", "
                + ArquivoInfo.formatarTamanho(arquivo.getTamanho()) + "]");
    }

    /** Arquivos aparecem só como descrição; o conteúdo vem por baixarArquivo. */
    public synchronized List<Mensagem> historicoPrivado(String usuario, String outroUsuario) throws ChatException {
        ConversaPrivada conversa = conversas.get(chaveDaConversa(usuario, usuarios.nomeOficial(outroUsuario)));
        if (conversa == null) {
            return new ArrayList<>();
        }
        conversa.marcarComoLida(usuario); // abriu a conversa: deixa de ser "nova mensagem"
        return conversa.getHistorico();
    }

    /** Conversas do usuário; a conversa com quem foi banido fica só leitura. */
    public synchronized List<ConversaPrivadaInfo> listarConversasPrivadas(String usuario) {
        List<ConversaPrivadaInfo> resultado = new ArrayList<>();
        for (ConversaPrivada conversa : conversas.values()) {
            if (conversa.envolve(usuario)) {
                String outroUsuario = conversa.getOutroUsuario(usuario);
                resultado.add(new ConversaPrivadaInfo(outroUsuario, !usuarios.isBanido(outroUsuario),
                        conversa.temMensagemNova(usuario)));
            }
        }
        return resultado;
    }

    /** Só quem participa da conversa consegue baixar o arquivo. */
    public synchronized Arquivo baixarArquivo(String usuario, String idArquivo) throws ChatException {
        for (ConversaPrivada conversa : conversas.values()) {
            if (conversa.envolve(usuario)) {
                Arquivo arquivo = conversa.getArquivo(idArquivo);
                if (arquivo != null) {
                    return arquivo;
                }
            }
        }
        throw new ChatException("Arquivo não encontrado.");
    }

    /** O usuário foi banido ou desbanido: quem conversava com ele vê a conversa fechar ou reabrir. */
    public synchronized void avisarDisponibilidade(String usuario) {
        ConversaPrivadaInfo conversaVista = new ConversaPrivadaInfo(usuario, !usuarios.isBanido(usuario), false);
        for (ConversaPrivada conversa : conversas.values()) {
            if (conversa.envolve(usuario)) {
                String outroUsuario = conversa.getOutroUsuario(usuario);
                ClienteCallback callbackDoOutro = usuarios.callbackDe(outroUsuario);
                if (callbackDoOutro != null) {
                    notificador.notificar(outroUsuario, callbackDoOutro,
                            callback -> callback.conversaAtualizada(conversaVista));
                }
            }
        }
    }

    /**
     * Desbanimento: a pessoa volta sem nada. As conversas antigas com ela são apagadas para todos,
     * e quem conversava com ela é avisado (a conversa some da lista "encerradas").
     */
    public synchronized void apagarConversasDe(String usuario) {
        List<String> quemConversava = new ArrayList<>();
        Iterator<ConversaPrivada> iterador = conversas.values().iterator();
        while (iterador.hasNext()) {
            ConversaPrivada conversa = iterador.next();
            if (conversa.envolve(usuario)) {
                quemConversava.add(conversa.getOutroUsuario(usuario));
                iterador.remove();
            }
        }
        ConversaPrivadaInfo conversaReaberta = new ConversaPrivadaInfo(usuario, true, false);
        for (String outroUsuario : quemConversava) {
            ClienteCallback callbackDoOutro = usuarios.callbackDe(outroUsuario);
            if (callbackDoOutro != null) {
                notificador.notificar(outroUsuario, callbackDoOutro,
                        callback -> callback.conversaAtualizada(conversaReaberta));
            }
        }
    }

    /** Devolve o nome oficial do destinatário; recusa a própria pessoa e quem foi banido. */
    private String validarDestinatario(String remetente, String destinatario) throws ChatException {
        String destino = usuarios.nomeOficial(destinatario);
        if (destino.equals(remetente)) {
            throw new ChatException("Escolha outro usuário.");
        }
        if (usuarios.isBanido(destino)) {
            throw new ChatException(destino + " foi banido; a conversa é somente leitura.");
        }
        return destino;
    }

    private ConversaPrivada conversaEntre(String usuario, String outroUsuario) {
        return conversas.computeIfAbsent(chaveDaConversa(usuario, outroUsuario),
                chave -> new ConversaPrivada(usuario, outroUsuario));
    }

    /** Mesma chave para "Ana e Bruno" e "Bruno e Ana": os nomes entram em ordem alfabética. */
    private static String chaveDaConversa(String usuario, String outroUsuario) {
        return usuario.compareTo(outroUsuario) < 0
                ? usuario + "|" + outroUsuario
                : outroUsuario + "|" + usuario;
    }

    /** Entrega a quem está online; quem está offline vê a mensagem no histórico ao voltar. */
    /** Sem callback não há como avisar agora: a conversa aparece como "nova mensagem" no próximo login. */
    private void marcarSeOffline(ConversaPrivada conversa, String destino) {
        if (usuarios.callbackDe(destino) == null) {
            conversa.marcarMensagemNova(destino);
        }
    }

    private void entregar(String usuario, Mensagem mensagem) {
        ClienteCallback callbackDoUsuario = usuarios.callbackDe(usuario);
        if (callbackDoUsuario != null) {
            notificador.notificar(usuario, callbackDoUsuario, callback -> callback.receberMensagem(mensagem));
        }
    }
}
