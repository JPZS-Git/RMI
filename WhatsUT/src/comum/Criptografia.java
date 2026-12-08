package comum;

import java.nio.charset.StandardCharsets;
import java.security.*;
import javax.crypto.*;
import javax.crypto.spec.PBEKeySpec;

// Proteção da senha: o cliente cifra com RSA e o servidor decifra e guarda só o hash PBKDF2 (esta classe não viaja pela rede).
public class Criptografia {

    // Algoritmo de cifra da senha; cliente e servidor precisam usar exatamente o mesmo.
    public static final String ALGORITMO_CIFRA = "RSA/ECB/OAEPWithSHA-256AndMGF1Padding";
    private static final int TAMANHO_CHAVE_RSA = 2048;
    private static final int ITERACOES_DO_HASH = 100000;
    private static final int TAMANHO_DO_HASH = 256;
    private static final SecureRandom GERADOR_ALEATORIO = new SecureRandom();

    // Gera-se o par de chaves RSA do servidor: a pública vai para os clientes e a privada nunca sai do servidor.
    public static KeyPair gerarChaves() {
        try {
            KeyPairGenerator gerador = KeyPairGenerator.getInstance("RSA");
            gerador.initialize(TAMANHO_CHAVE_RSA);
            return gerador.generateKeyPair();
        } catch (GeneralSecurityException erro) {
            throw new IllegalStateException("RSA indisponível no JDK.", erro);
        }
    }

    // Cifra-se a senha no cliente com a chave pública do servidor: só a chave privada dele consegue ler.
    public static byte[] cifrar(String senha, PublicKey chavePublica) throws ChatException {
        try {
            Cipher cifra = Cipher.getInstance(ALGORITMO_CIFRA);
            cifra.init(Cipher.ENCRYPT_MODE, chavePublica);
            return cifra.doFinal(senha.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException erro) {
            throw new ChatException("Não foi possível cifrar a senha.");
        }
    }

    // Decifra-se a senha no servidor com a chave privada.
    public static String decifrar(byte[] senhaCifrada, PrivateKey chavePrivada) throws ChatException {
        try {
            Cipher cifra = Cipher.getInstance(ALGORITMO_CIFRA);
            cifra.init(Cipher.DECRYPT_MODE, chavePrivada);
            return new String(cifra.doFinal(senhaCifrada), StandardCharsets.UTF_8);
        } catch (GeneralSecurityException erro) {
            throw new ChatException("Não foi possível ler a senha.");
        }
    }

    // Sorteia-se o salt de 16 bytes, que faz senhas iguais terem hashes diferentes.
    public static byte[] gerarSalt() {
        byte[] salt = new byte[16];
        GERADOR_ALEATORIO.nextBytes(salt);
        return salt;
    }

    // Calcula-se o hash PBKDF2 da senha com o salt; o servidor guarda só esse resultado.
    public static byte[] calcularHash(String senha, byte[] salt) {
        PBEKeySpec especificacao = new PBEKeySpec(senha.toCharArray(), salt, ITERACOES_DO_HASH, TAMANHO_DO_HASH);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(especificacao).getEncoded();
        } catch (GeneralSecurityException erro) {
            throw new IllegalStateException("PBKDF2 indisponível no JDK.", erro);
        }
    }

    // Confere-se a senha calculando o hash de novo; isEqual leva o mesmo tempo acertando ou errando.
    public static boolean senhaConfere(String senha, byte[] salt, byte[] hashGuardado) {
        return MessageDigest.isEqual(calcularHash(senha, salt), hashGuardado);
    }
}
