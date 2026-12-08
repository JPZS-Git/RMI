package whatsut.comum.dto;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/** Retrato de um grupo montado para um usuário; a situação é a relação dele com o grupo. */
public class GrupoInfo implements Serializable {

    private static final long serialVersionUID = 1L;

    public enum Situacao {
        NAO_MEMBRO,
        PENDENTE,
        MEMBRO,
        /** Vê o histórico até a saída e pode pedir para voltar. */
        SAIU,
        /** Vê o histórico até a exclusão; só volta se o admin adicionar. */
        EXCLUIDO;

        // Sem efeito em enum (ver RegraSucessao).
        private static final long serialVersionUID = 1L;
    }

    private final String nome;
    private final String admin;
    private final RegraSucessao regra;
    // ArrayList, e não List: o tipo do campo precisa ser serializável (List é só uma interface).
    private final ArrayList<String> membros;
    private final boolean eliminado;
    private final Situacao situacao;
    // Chegou mensagem enquanto o usuário estava offline e ele ainda não abriu o grupo.
    private final boolean temMensagemNova;

    public GrupoInfo(String nome, String admin, RegraSucessao regra, List<String> membros,
                     boolean eliminado, Situacao situacao, boolean temMensagemNova) {
        this.nome = nome;
        this.admin = admin;
        this.regra = regra;
        this.membros = new ArrayList<>(membros);
        this.eliminado = eliminado;
        this.situacao = situacao;
        this.temMensagemNova = temMensagemNova;
    }

    public String getNome() {
        return nome;
    }

    /** Admin atual; null quando o grupo foi eliminado. */
    public String getAdmin() {
        return admin;
    }

    public RegraSucessao getRegra() {
        return regra;
    }

    /** Membros na ordem de entrada: o primeiro é o mais antigo. */
    public List<String> getMembros() {
        return membros;
    }

    public boolean isEliminado() {
        return eliminado;
    }

    public Situacao getSituacao() {
        return situacao;
    }

    public boolean temMensagemNova() {
        return temMensagemNova;
    }

    public boolean isAdmin(String usuario) {
        return usuario.equals(admin);
    }

    public boolean podeEnviar() {
        return situacao == Situacao.MEMBRO && !eliminado;
    }

    @Override
    public String toString() {
        return nome;
    }
}
