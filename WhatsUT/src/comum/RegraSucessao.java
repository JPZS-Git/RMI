package comum;

// Regra escolhida na criação do grupo: o que acontece quando o admin sai.
public enum RegraSucessao {

    ALEATORIO("Sortear um membro para ser o admin"),
    MAIS_ANTIGO("O membro mais antigo vira o admin"),
    ELIMINAR("Eliminar o grupo");

    // O enum é serializado pelo nome da constante, então este número não é usado; fica declarado por exigência do trabalho.
    private static final long serialVersionUID = 1L;

    private final String descricao;

    // Guarda-se o texto mostrado na caixa de escolha da regra.
    RegraSucessao(String descricao) {
        this.descricao = descricao;
    }

    // Devolve-se o texto da regra para a tela.
    @Override
    public String toString() {
        return descricao;
    }
}
