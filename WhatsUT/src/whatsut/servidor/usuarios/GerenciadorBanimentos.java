package whatsut.servidor.usuarios;

import java.util.ArrayList;
import java.util.List;

import whatsut.comum.ChatException;
import whatsut.comum.ClienteCallback;
import whatsut.servidor.eventos.OuvinteServidor;
import whatsut.servidor.grupos.GerenciadorGrupos;
import whatsut.servidor.modelo.PedidoBanimento;
import whatsut.servidor.notificacao.Notificador;
import whatsut.servidor.privado.GerenciadorPrivado;

/**
 * Banimento do aplicativo: qualquer usuário pede, o operador decide na tela do servidor.
 * Ordem dos locks: este gerenciador chama grupos, privado e usuários, nunca o contrário.
 */
public class GerenciadorBanimentos {

    private final List<PedidoBanimento> pedidos = new ArrayList<>();
    private final GerenciadorUsuarios usuarios;
    private final GerenciadorGrupos grupos;
    private final GerenciadorPrivado privado;
    private final Notificador notificador;
    private final OuvinteServidor ouvinte;

    public GerenciadorBanimentos(GerenciadorUsuarios usuarios, GerenciadorGrupos grupos, GerenciadorPrivado privado,
                                 Notificador notificador, OuvinteServidor ouvinte) {
        this.usuarios = usuarios;
        this.grupos = grupos;
        this.privado = privado;
        this.notificador = notificador;
        this.ouvinte = ouvinte;
    }

    public synchronized void pedirBanimento(String solicitante, String alvo, String motivo) throws ChatException {
        if (motivo.isBlank()) {
            throw new ChatException("Informe o motivo.");
        }
        String alvoOficial = usuarios.nomeOficial(alvo);
        if (alvoOficial.equals(solicitante)) {
            throw new ChatException("Você não pode pedir o próprio banimento.");
        }
        if (usuarios.isBanido(alvoOficial)) {
            throw new ChatException(alvoOficial + " já está banido.");
        }
        if (buscarPedido(solicitante, alvoOficial) != null) {
            throw new ChatException("Seu pedido contra " + alvoOficial + " já está com o operador do servidor.");
        }
        pedidos.add(new PedidoBanimento(solicitante, alvoOficial, motivo.trim()));
        ouvinte.registrarLog(solicitante + " pediu o banimento de " + alvoOficial + ": " + motivo.trim());
        ouvinte.pedidosBanimentoAtualizados(new ArrayList<>(pedidos));
    }

    /** Chamado pela tela do servidor quando o operador decide. */
    public synchronized void responderPedido(String solicitante, String alvo, boolean aceitar) throws ChatException {
        PedidoBanimento pedido = buscarPedido(solicitante, alvo);
        if (pedido == null) {
            throw new ChatException("Esse pedido não existe mais.");
        }
        if (aceitar) {
            banir(pedido.getAlvo(), pedido.getMotivo());
        } else {
            pedidos.remove(pedido);
            avisar(solicitante, "Seu pedido para banir " + alvo + " foi recusado.");
        }
        ouvinte.pedidosBanimentoAtualizados(new ArrayList<>(pedidos));
    }

    /** Chamado pela tela do servidor. A pessoa volta a poder entrar, mas sem nada do que tinha. */
    public synchronized void desbanir(String usuario) {
        usuarios.desbanir(usuario);
        privado.apagarConversasDe(usuario);
        grupos.esquecerUsuario(usuario);
        ouvinte.registrarLog(usuario + " foi desbanido (volta sem conversas e sem grupos)");
    }

    private void banir(String alvo, String motivo) {
        ouvinte.registrarLog(alvo + " foi banido: " + motivo);
        // Lido antes de banir: depois disso a pessoa já está desconectada.
        ClienteCallback callbackDoAlvo = usuarios.callbackDe(alvo);
        usuarios.banir(alvo);
        if (callbackDoAlvo != null) {
            notificador.notificar(alvo, callbackDoAlvo, callback -> callback.voceFoiBanido(motivo));
        }
        grupos.removerDeTodosOsGrupos(alvo);
        privado.avisarDisponibilidade(alvo);
        responderTodosOsPedidosContra(alvo);
    }

    /** Todos que pediram o banimento dessa pessoa recebem a resposta, e os pedidos saem da lista. */
    private void responderTodosOsPedidosContra(String alvo) {
        for (PedidoBanimento pedido : pedidos) {
            if (pedido.getAlvo().equals(alvo)) {
                avisar(pedido.getSolicitante(), "Seu pedido para banir " + alvo + " foi aceito.");
            }
        }
        pedidos.removeIf(pedido -> pedido.getAlvo().equals(alvo));
    }

    private PedidoBanimento buscarPedido(String solicitante, String alvo) {
        for (PedidoBanimento pedido : pedidos) {
            if (pedido.getSolicitante().equals(solicitante) && pedido.getAlvo().equals(alvo)) {
                return pedido;
            }
        }
        return null;
    }

    private void avisar(String usuario, String texto) {
        ClienteCallback callbackDoUsuario = usuarios.callbackDe(usuario);
        if (callbackDoUsuario != null) {
            notificador.notificar(usuario, callbackDoUsuario, callback -> callback.aviso(texto));
        }
    }
}
