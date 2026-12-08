package servidor;

import java.rmi.RemoteException;
import java.util.concurrent.*;

import comunicacao.ClienteCallback;

// Fila dos callbacks do servidor: uma única thread chama os clientes, em ordem e fora do lock, e um cliente lento não trava o servidor.
public class FilaDeAvisos {

    // Uma chamada a um callback; existe porque o Runnable do Java não pode lançar RemoteException.
    public interface AvisoAoCliente {
        void enviar(ClienteCallback callback) throws RemoteException;
    }

    private final ExecutorService fila = Executors.newSingleThreadExecutor();
    private final ServicoChatImpl servico;

    // Cria-se a fila; ela avisa o serviço quando um cliente não responde.
    public FilaDeAvisos(ServicoChatImpl servico) {
        this.servico = servico;
    }

    // Põe-se o callback na fila; se o cliente não responder, ele é marcado como offline.
    public void avisar(Usuario usuario, AvisoAoCliente aviso) {
        ClienteCallback callback = usuario.getCallback();
        if (callback == null || fila.isShutdown()) {
            return;
        }
        fila.execute(() -> {
            try {
                aviso.enviar(callback);
            } catch (RemoteException erro) {
                servico.marcarOffline(usuario, callback);
            }
        });
    }

    // Fecha-se a fila para novos avisos; os que já estão nela ainda são enviados.
    public void fechar() {
        fila.shutdown();
    }

    // Espera-se até 5 segundos a fila terminar os avisos que restam.
    public void esperarTerminar() {
        try {
            fila.awaitTermination(5, TimeUnit.SECONDS);
        } catch (InterruptedException erro) {
            Thread.currentThread().interrupt();
        }
    }
}
