package whatsut.servidor.seguranca;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** Calcula e confere o hash da senha (PBKDF2): o servidor nunca guarda a senha em si. */
public class HashSenha {

    private static final String ALGORITMO = "PBKDF2WithHmacSHA256";
    // Repetições do cálculo: quanto mais, mais lento fica testar senhas por tentativa e erro.
    private static final int ITERACOES = 100_000;
    private static final int TAMANHO_HASH_BITS = 256;
    private static final int TAMANHO_SALT_BYTES = 16;

    private static final SecureRandom GERADOR_ALEATORIO = new SecureRandom();

    /** Valor aleatório misturado à senha: duas senhas iguais geram hashes diferentes. */
    public static byte[] gerarSalt() {
        byte[] salt = new byte[TAMANHO_SALT_BYTES];
        GERADOR_ALEATORIO.nextBytes(salt);
        return salt;
    }

    public static byte[] calcularHash(String senha, byte[] salt) {
        PBEKeySpec especificacao = new PBEKeySpec(senha.toCharArray(), salt, ITERACOES, TAMANHO_HASH_BITS);
        try {
            return SecretKeyFactory.getInstance(ALGORITMO).generateSecret(especificacao).getEncoded();
        } catch (GeneralSecurityException erro) {
            // Não deveria acontecer: o algoritmo faz parte do JDK.
            throw new IllegalStateException("Algoritmo " + ALGORITMO + " indisponível", erro);
        }
    }

    /** Recalcula o hash e compara em tempo constante (não revela onde está a diferença). */
    public static boolean conferir(String senha, byte[] salt, byte[] hashGuardado) {
        return MessageDigest.isEqual(calcularHash(senha, salt), hashGuardado);
    }
}
