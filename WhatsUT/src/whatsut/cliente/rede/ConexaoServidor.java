package whatsut.cliente.rede;

import java.rmi.NotBoundException;
import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.UnicastRemoteObject;

import whatsut.cliente.SessaoCliente;
import whatsut.comum.ChatException;
import whatsut.comum.ClienteCallback;
import whatsut.comum.ServicoChat;

/** Localiza o servidor (Registry e lookup) e faz o login ou o cadastro, devolvendo a sessão. */
public class ConexaoServidor {

    /** O servidor pode estar em outra máquina: o cliente o encontra pelo host e pela porta do Registry. */
    public static ServicoChat localizar(String host, int porta) throws RemoteException, ChatException {
        Registry registry = LocateRegistry.getRegistry(host, porta);
        try {
            // O lookup devolve Remote. O objeto é um stub que implementa ServicoChat:
            // este cast para a interface é o único do projeto.
            return (ServicoChat) registry.lookup(ServicoChat.NOME_SERVICO);
        } catch (NotBoundException erro) {
            throw new ChatException("Há um Registry nesse endereço, mas o WhatsUT não está registrado nele.");
        }
    }

    /** Cifra a senha, exporta o callback e entra (ou se cadastra). */
    public static SessaoCliente entrar(ServicoChat servico, String nome, String senha, boolean novoCadastro,
                                       OuvinteCliente ouvinte) throws RemoteException, ChatException {
        byte[] senhaCifrada = CifraSenha.cifrar(senha, servico.obterChavePublica());
        ClienteCallback callback = new ClienteCallbackImpl(ouvinte);
        try {
            // O callback vai por referência: o servidor recebe um stub que aponta para esta máquina.
            String token = novoCadastro
                    ? servico.cadastrar(nome, senhaCifrada, callback)
                    : servico.login(nome, senhaCifrada, callback);
            return new SessaoCliente(servico, token, nome, callback);
        } catch (ChatException | RemoteException erro) {
            // Não entrou: o callback não será usado.
            UnicastRemoteObject.unexportObject(callback, true);
            throw erro;
        }
    }
}
