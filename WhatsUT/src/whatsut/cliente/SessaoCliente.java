package whatsut.cliente;

import java.rmi.NoSuchObjectException;
import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;

import whatsut.comum.ClienteCallback;
import whatsut.comum.ServicoChat;

/** Sessão aberta no servidor: o stub do serviço, o token e o callback exportado. */
public class SessaoCliente {

    private final ServicoChat servico;
    private final String token;
    private final String nome;
    private final ClienteCallback callback;

    public SessaoCliente(ServicoChat servico, String token, String nome, ClienteCallback callback) {
        this.servico = servico;
        this.token = token;
        this.nome = nome;
        this.callback = callback;
    }

    /** Stub do servidor: cada chamada vai pela rede até o ServicoChatImpl. */
    public ServicoChat getServico() {
        return servico;
    }

    /** Vai em toda chamada: é por ele que o servidor sabe quem está chamando. */
    public String getToken() {
        return token;
    }

    /** Nome como foi digitado no login (o servidor ignora maiúsculas). */
    public String getNome() {
        return nome;
    }

    /** Saída normal: avisa o servidor e tira o callback do ar. */
    public void encerrar() {
        try {
            servico.logout(token);
        } catch (RemoteException erro) {
            // Servidor fora do ar: não há a quem avisar; o callback é fechado mesmo assim.
        }
        fecharCallback();
    }

    /** Tira o callback do ar: o servidor não consegue mais chamá-lo (usado também quando o servidor encerra). */
    public void fecharCallback() {
        try {
            UnicastRemoteObject.unexportObject(callback, true);
        } catch (NoSuchObjectException erro) {
            // Já estava fora do ar.
        }
    }
}
