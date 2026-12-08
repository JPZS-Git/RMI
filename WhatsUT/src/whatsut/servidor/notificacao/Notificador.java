package whatsut.servidor.notificacao;

import java.rmi.RemoteException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.BiConsumer;

import whatsut.comum.ClienteCallback;

/** Faz todas as chamadas do servidor aos clientes (callbacks), numa thread própria. */
public class Notificador {

    /** Uma chamada a um callback. Existe porque Consumer, do Java, não pode lançar RemoteException. */
    public interface AcaoCallback {
        void executar(ClienteCallback callback) throws RemoteException;
    }

    // Uma única thread: os avisos chegam aos clientes na mesma ordem em que foram enviados.
    private final ExecutorService filaDeAvisos = Executors.newSingleThreadExecutor();
    private BiConsumer<String, ClienteCallback> aoPerderConexao;

    /** Quem avisar quando um cliente não responde (configurado depois, porque os dois dependem um do outro). */
    public void definirAoPerderConexao(BiConsumer<String, ClienteCallback> aoPerderConexao) {
        this.aoPerderConexao = aoPerderConexao;
    }

    /** Agenda a chamada e retorna na hora: quem chamou libera o lock sem esperar a rede. */
    public void notificar(String usuario, ClienteCallback callback, AcaoCallback acao) {
        filaDeAvisos.execute(() -> {
            try {
                acao.executar(callback);
            } catch (RemoteException erro) {
                aoPerderConexao.accept(usuario, callback);
            }
        });
    }

    /** Ping síncrono, usado no login para saber se a sessão antiga ainda responde. */
    public boolean estaVivo(ClienteCallback callback) {
        try {
            callback.ping();
            return true;
        } catch (RemoteException erro) {
            return false;
        }
    }

    /** Envia os avisos que ainda estão na fila e desliga a thread (ao parar o servidor). */
    public void encerrar() {
        filaDeAvisos.shutdown();
    }
}
