package whatsut.servidor.modelo;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import whatsut.comum.dto.Mensagem;
import whatsut.comum.dto.RegraSucessao;

/** Grupo de conversa com um único admin. Protegido pelos gerenciadores. */
public class Grupo {

    private final String nome;
    private final RegraSucessao regra;
    private String admin;
    // LinkedHashSet mantém a ordem de entrada: o primeiro é o membro mais antigo.
    private final Set<String> membros = new LinkedHashSet<>();
    private final List<Mensagem> historico = new ArrayList<>();
    // Quem saiu ou foi excluído e ainda vê o grupo -> quantas mensagens existiam na saída.
    private final Map<String, Integer> mensagensVisiveis = new HashMap<>();
    private final Set<String> excluidos = new HashSet<>();
    // Quem recebeu mensagem enquanto estava offline e ainda não abriu o grupo.
    private final Set<String> comMensagemNova = new HashSet<>();
    // Quem excluiu o grupo da própria lista: o grupo não aparece mais para essa pessoa.
    private final Set<String> ocultoPara = new HashSet<>();
    // Quem excluiu o grupo e foi adicionado de novo -> a partir de qual mensagem passa a ver.
    private final Map<String, Integer> inicioPara = new HashMap<>();
    private boolean eliminado;

    /** O criador é o primeiro membro e o admin. */
    public Grupo(String nome, RegraSucessao regra, String criador) {
        this.nome = nome;
        this.regra = regra;
        this.admin = criador;
        membros.add(criador);
    }

    /** Também serve para o admin trazer de volta quem foi excluído. */
    public void adicionarMembro(String usuario) {
        membros.add(usuario);
        excluidos.remove(usuario);
        mensagensVisiveis.remove(usuario);
        if (ocultoPara.remove(usuario)) {
            inicioPara.put(usuario, historico.size()); // tinha excluído o grupo: começa do zero
        }
    }

    /** A partir daqui o usuário só vê as mensagens que já existiam. */
    public void registrarSaida(String usuario, boolean foiExcluido) {
        membros.remove(usuario);
        mensagensVisiveis.put(usuario, historico.size());
        if (foiExcluido) {
            excluidos.add(usuario);
        }
    }

    /** "Excluir grupo": some da lista dessa pessoa, junto com o histórico que ela via. */
    public void ocultarPara(String usuario) {
        mensagensVisiveis.remove(usuario);
        comMensagemNova.remove(usuario);
        ocultoPara.add(usuario);
    }

    /** Desbanimento: o grupo deixa de mostrar o histórico para a pessoa e tira o bloqueio de excluída. */
    public void esquecer(String usuario) {
        mensagensVisiveis.remove(usuario);
        excluidos.remove(usuario);
        comMensagemNova.remove(usuario);
        ocultoPara.remove(usuario);
        inicioPara.remove(usuario);
    }

    public void definirAdmin(String usuario) {
        admin = usuario;
    }

    public void eliminar() {
        eliminado = true;
        admin = null;
    }

    public void adicionarMensagem(Mensagem mensagem) {
        historico.add(mensagem);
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

    /**
     * Membro vê até a última mensagem; quem saiu, até a saída. Começa do início, exceto para quem
     * excluiu o grupo e voltou. Devolve cópia (o RMI serializa fora do lock).
     */
    public List<Mensagem> historicoVisivelPara(String usuario) {
        int inicio = inicioPara.getOrDefault(usuario, 0);
        int fim = historico.size();
        if (!membros.contains(usuario)) {
            fim = mensagensVisiveis.getOrDefault(usuario, 0);
        }
        return new ArrayList<>(historico.subList(inicio, fim));
    }

    public boolean isMembro(String usuario) {
        return membros.contains(usuario);
    }

    public boolean isExcluido(String usuario) {
        return excluidos.contains(usuario);
    }

    public boolean isOcultoPara(String usuario) {
        return ocultoPara.contains(usuario);
    }

    /** Membro, ou ex-membro que ainda não excluiu o grupo. */
    public boolean podeVer(String usuario) {
        return membros.contains(usuario) || mensagensVisiveis.containsKey(usuario);
    }

    public String getNome() {
        return nome;
    }

    public RegraSucessao getRegra() {
        return regra;
    }

    /** Admin atual; null depois que o grupo foi eliminado. */
    public String getAdmin() {
        return admin;
    }

    /** Membros na ordem de entrada. */
    public List<String> getMembros() {
        return new ArrayList<>(membros);
    }

    public boolean isEliminado() {
        return eliminado;
    }
}
