package whatsut.comum.dto;

/** Regra escolhida na criação do grupo: o que acontece quando o admin sai. */
public enum RegraSucessao {

    ALEATORIO("Membro aleatório"),
    MAIS_ANTIGO("Membro mais antigo"),
    ESCOLHER_MEMBRO("Admin escolhe um membro ao sair"),
    ELIMINAR("Eliminar o grupo");

    // Sem efeito em enum (o Java serializa a constante pelo nome); declarado por exigência do trabalho.
    private static final long serialVersionUID = 1L;

    private final String descricao;

    RegraSucessao(String descricao) {
        this.descricao = descricao;
    }

    @Override
    public String toString() {
        return descricao;
    }
}
