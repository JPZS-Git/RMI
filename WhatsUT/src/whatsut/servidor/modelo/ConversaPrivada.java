package whatsut.servidor.modelo;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import whatsut.comum.dto.Arquivo;
import whatsut.comum.dto.Mensagem;

/** Conversa entre dois usuários: histórico e arquivos enviados. Protegida pelos gerenciadores. */
public class ConversaPrivada {

    private final String primeiroUsuario;
    private final String segundoUsuario;
    private final List<Mensagem> historico = new ArrayList<>();
    private final Map<String, Arquivo> arquivos = new HashMap<>();
    // Quem recebeu mensagem enquanto estava offline e ainda não abriu a conversa.
    private final Set<String> comMensagemNova = new HashSet<>();

    public ConversaPrivada(String primeiroUsuario, String segundoUsuario) {
        this.primeiroUsuario = primeiroUsuario;
        this.segundoUsuario = segundoUsuario;
    }

    public boolean envolve(String usuario) {
        return usuario.equals(primeiroUsuario) || usuario.equals(segundoUsuario);
    }

    public String getOutroUsuario(String usuario) {
        return usuario.equals(primeiroUsuario) ? segundoUsuario : primeiroUsuario;
    }

    public void adicionarMensagem(Mensagem mensagem) {
        historico.add(mensagem);
    }

    /** Devolve uma cópia: o RMI serializa a lista depois que o gerenciador já liberou o lock. */
    public List<Mensagem> getHistorico() {
        return new ArrayList<>(historico);
    }

    public void guardarArquivo(String id, Arquivo arquivo) {
        arquivos.put(id, arquivo);
    }

    /** Arquivo com esse id; null se não pertence a esta conversa. */
    public Arquivo getArquivo(String id) {
        return arquivos.get(id);
    }

    public void marcarMensagemNova(String usuario) {
        comMensagemNova.add(usuario);
    }

    public void marcarComoLida(String usuario) {
        comMensagemNova.remove(usuario);
    }

    public boolean temMensagemNova(String usuario) {
        return comMensagemNova.contains(usuario);
    }
}
