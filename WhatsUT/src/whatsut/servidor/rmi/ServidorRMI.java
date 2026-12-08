package whatsut.servidor.rmi;

import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.UnicastRemoteObject;
import java.util.List;
import java.util.Map;

import whatsut.comum.ChatException;
import whatsut.comum.ClienteCallback;
import whatsut.comum.ServicoChat;
import whatsut.servidor.ConfiguracaoServidor;
import whatsut.servidor.eventos.OuvinteServidor;
import whatsut.servidor.grupos.GerenciadorGrupos;
import whatsut.servidor.notificacao.Notificador;
import whatsut.servidor.privado.GerenciadorPrivado;
import whatsut.servidor.seguranca.ChavesRSA;
import whatsut.servidor.usuarios.GerenciadorBanimentos;
import whatsut.servidor.usuarios.GerenciadorSessoes;
import whatsut.servidor.usuarios.GerenciadorUsuarios;

/** Liga e desliga o servidor; é por esta classe que a tela do servidor fala com o resto do sistema. */
public class ServidorRMI {

    private final ConfiguracaoServidor configuracao;
    private final OuvinteServidor ouvinte;
    private Registry registry;
    private ServicoChat servico;
    private Notificador notificador;
    private GerenciadorUsuarios usuarios;
    private GerenciadorBanimentos banimentos;

    public ServidorRMI(ConfiguracaoServidor configuracao, OuvinteServidor ouvinte) {
        this.configuracao = configuracao;
        this.ouvinte = ouvinte;
    }

    /** Cria os gerenciadores (estado novo, em memória), o Registry, e publica o serviço. */
    public void iniciar() throws RemoteException {
        // Precisa vir antes de exportar: é o endereço que vai dentro dos stubs entregues aos clientes.
        if (!configuracao.getIp().isEmpty()) {
            System.setProperty("java.rmi.server.hostname", configuracao.getIp());
        }
        ChavesRSA chaves = new ChavesRSA();
        GerenciadorSessoes sessoes = new GerenciadorSessoes();
        notificador = new Notificador();
        usuarios = new GerenciadorUsuarios(chaves, sessoes, notificador, ouvinte);
        notificador.definirAoPerderConexao(usuarios::marcarOffline);
        GerenciadorPrivado privado = new GerenciadorPrivado(usuarios, notificador, ouvinte, configuracao);
        GerenciadorGrupos grupos = new GerenciadorGrupos(usuarios, notificador, ouvinte);
        banimentos = new GerenciadorBanimentos(usuarios, grupos, privado, notificador, ouvinte);

        servico = new ServicoChatImpl(chaves, sessoes, usuarios, privado, grupos, banimentos);
        registry = LocateRegistry.createRegistry(configuracao.getPorta());
        registry.rebind(ServicoChat.NOME_SERVICO, servico);
        ouvinte.registrarLog("Servidor iniciado na porta " + configuracao.getPorta());
    }

    /** Avisa os clientes, tira o serviço e o Registry do ar e libera a porta. */
    public void parar() throws RemoteException {
        for (Map.Entry<String, ClienteCallback> online : usuarios.callbacksOnline().entrySet()) {
            notificador.notificar(online.getKey(), online.getValue(), callback -> callback.servidorEncerrando());
        }
        notificador.encerrar();
        UnicastRemoteObject.unexportObject(servico, true);
        UnicastRemoteObject.unexportObject(registry, true);
        // O estado era só em memória: a tela zera as listas.
        ouvinte.usuariosAtualizados(List.of(), List.of());
        ouvinte.pedidosBanimentoAtualizados(List.of());
        ouvinte.registrarLog("Servidor parado");
    }

    // ------------------------------------------------- decisões do operador (tela)

    public void responderPedidoBanimento(String solicitante, String alvo, boolean aceitar) throws ChatException {
        banimentos.responderPedido(solicitante, alvo, aceitar);
    }

    public void desbanir(String usuario) {
        banimentos.desbanir(usuario);
    }
}
