package servidor;

import java.util.*;

import comum.*;

// Grupo de conversa guardado no servidor: admin, regra, membros, pedidos, banidos e histórico.
public class Grupo {

    private final String nome;
    private final RegraSucessao regra;
    private String nomeAdmin;
    // Em ordem de entrada: o primeiro da lista é o membro mais antigo.
    private final List<String> membros = new ArrayList<>();
    private final List<String> pedidos = new ArrayList<>();
    private final List<String> banidos = new ArrayList<>();
    private final List<Mensagem> historico = new ArrayList<>();

    // Cria-se o grupo e o criador vira admin e primeiro membro.
    public Grupo(String nome, RegraSucessao regra, String criador) {
        this.nome = nome;
        this.regra = regra;
        this.nomeAdmin = criador;
        membros.add(criador);
    }

    // Devolve-se o nome do grupo.
    public String getNome() {
        return nome;
    }

    // Devolve-se a regra de sucessão escolhida na criação.
    public RegraSucessao getRegra() {
        return regra;
    }

    // Devolve-se o nome do admin atual.
    public String getNomeAdmin() {
        return nomeAdmin;
    }

    // Troca-se o admin (quando o admin sai e a regra escolhe outro).
    public void setNomeAdmin(String nomeAdmin) {
        this.nomeAdmin = nomeAdmin;
    }

    // Devolve-se a lista de membros (o servidor a altera direto).
    public List<String> getMembros() {
        return membros;
    }

    // Devolve-se a lista de quem pediu para entrar e espera o admin.
    public List<String> getPedidos() {
        return pedidos;
    }

    // Devolve-se a lista de quem foi banido do grupo e não pode pedir entrada de novo.
    public List<String> getBanidos() {
        return banidos;
    }

    // Devolve-se o histórico de mensagens do grupo.
    public List<Mensagem> getHistorico() {
        return historico;
    }

    // Monta-se o retrato do grupo que vai para os clientes (o GrupoInfo copia as listas).
    public GrupoInfo paraInfo() {
        return new GrupoInfo(nome, nomeAdmin, membros, pedidos);
    }
}
