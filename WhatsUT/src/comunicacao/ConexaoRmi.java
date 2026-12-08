package comunicacao;

import java.rmi.*;
import java.rmi.registry.*;
import java.rmi.server.UnicastRemoteObject;

import comum.ChatException;

// Toda a montagem do RMI num lugar só: o servidor publica o serviço, o cliente o procura e os dois tiram seus objetos do ar.
public class ConexaoRmi {

    // Nome com que o serviço é publicado no registro RMI e procurado pelo cliente.
    public static final String NOME_SERVICO = "WhatsUT";
    // Porta padrão do registro RMI.
    public static final int PORTA_PADRAO = 1099;

    // (Servidor) Define-se o IP que vai dentro dos stubs; precisa ser chamado antes de exportar qualquer objeto.
    public static void anunciarEndereco(String ip) {
        if (!ip.isEmpty()) {
            System.setProperty("java.rmi.server.hostname", ip);
        }
    }

    // (Servidor) Cria-se o registro RMI na porta e publica-se nele o serviço com o nome "WhatsUT".
    public static Registry publicar(int porta, ServicoChat servico) throws RemoteException {
        Registry registry = LocateRegistry.createRegistry(porta);
        registry.rebind(NOME_SERVICO, servico);
        return registry;
    }

    // (Cliente) Acha-se o registro do servidor e pega-se o stub do serviço pelo nome.
    public static ServicoChat procurar(String ip, int porta) throws RemoteException, ChatException {
        Registry registry = LocateRegistry.getRegistry(ip, porta);
        try {
            // O único typecast do projeto: o lookup devolve Remote, e o objeto é um stub que implementa ServicoChat.
            return (ServicoChat) registry.lookup(NOME_SERVICO);
        } catch (NotBoundException erro) {
            throw new ChatException("O WhatsUT não está publicado nesse servidor.");
        }
    }

    // (Os dois lados) Tira-se o objeto do ar: ele para de receber chamadas pela rede.
    public static void tirarDoAr(Remote objeto) {
        try {
            UnicastRemoteObject.unexportObject(objeto, true);
        } catch (NoSuchObjectException erro) {
            // Já estava fora do ar: não há nada a fazer.
        }
    }
}
