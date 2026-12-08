package whatsut.servidor.grupos;

import java.util.List;
import java.util.Random;

import whatsut.comum.dto.RegraSucessao;

/** Decide quem vira admin quando o admin deixa o grupo, conforme a regra escolhida na criação. */
public class Sucessao {

    private static final Random SORTEIO = new Random();

    /**
     * Devolve o novo admin, ou null quando o grupo deve ser eliminado.
     * O sucessorEscolhido é null quando o admin não pôde escolher (foi banido).
     */
    public static String escolherNovoAdmin(RegraSucessao regra, List<String> membrosRestantes,
                                           String sucessorEscolhido) {
        if (membrosRestantes.isEmpty()) {
            return null;
        }
        return switch (regra) {
            case ALEATORIO -> membrosRestantes.get(SORTEIO.nextInt(membrosRestantes.size()));
            case MAIS_ANTIGO -> membrosRestantes.get(0);
            // Sem escolha do admin, vale o membro mais antigo.
            case ESCOLHER_MEMBRO -> sucessorEscolhido != null ? sucessorEscolhido : membrosRestantes.get(0);
            case ELIMINAR -> null;
        };
    }
}
