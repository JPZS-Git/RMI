package whatsut.cliente.gui;

import java.awt.Component;
import java.rmi.RemoteException;

import javax.swing.JOptionPane;

import whatsut.comum.ChatException;

/** Chamadas ao servidor feitas pelas telas: mostram o erro ao usuário em vez de repetir try/catch em cada botão. */
public final class ChamadaRemota {

    /** Chamada sem resultado (ex.: enviar uma mensagem). */
    public interface Acao {
        void executar() throws RemoteException, ChatException;
    }

    /** Chamada que devolve algo (ex.: o histórico). */
    public interface Consulta<T> {
        T executar() throws RemoteException, ChatException;
    }

    /** Devolve true se deu certo; se não, o erro já foi mostrado. */
    public static boolean executar(Component tela, Acao acao) {
        try {
            acao.executar();
            return true;
        } catch (ChatException erro) {
            mostrarRecusa(tela, erro);
        } catch (RemoteException erro) {
            mostrarFalhaDeConexao(tela);
        }
        return false;
    }

    /** Devolve o resultado, ou null se deu errado (o erro já foi mostrado). */
    public static <T> T consultar(Component tela, Consulta<T> consulta) {
        try {
            return consulta.executar();
        } catch (ChatException erro) {
            mostrarRecusa(tela, erro);
        } catch (RemoteException erro) {
            mostrarFalhaDeConexao(tela);
        }
        return null;
    }

    /** ChatException: a comunicação funcionou, mas o servidor recusou; a mensagem explica o motivo. */
    private static void mostrarRecusa(Component tela, ChatException erro) {
        JOptionPane.showMessageDialog(tela, erro.getMessage(), "Não foi possível", JOptionPane.WARNING_MESSAGE);
    }

    /** RemoteException: a comunicação com o servidor falhou. */
    private static void mostrarFalhaDeConexao(Component tela) {
        JOptionPane.showMessageDialog(tela, "Sem comunicação com o servidor.", "Erro de conexão",
                JOptionPane.ERROR_MESSAGE);
    }
}
