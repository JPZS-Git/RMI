package whatsut.servidor.seguranca;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.security.PublicKey;

import javax.crypto.Cipher;

import whatsut.comum.ChatException;
import whatsut.comum.ServicoChat;

/** Par de chaves RSA do servidor: o cliente cifra a senha com a chave pública; só a privada decifra. */
public class ChavesRSA {

    private static final int TAMANHO_CHAVE_BITS = 2048;

    private final KeyPair parDeChaves;

    public ChavesRSA() {
        try {
            KeyPairGenerator gerador = KeyPairGenerator.getInstance("RSA");
            gerador.initialize(TAMANHO_CHAVE_BITS);
            parDeChaves = gerador.generateKeyPair();
        } catch (NoSuchAlgorithmException erro) {
            // Não deveria acontecer: RSA faz parte do JDK.
            throw new IllegalStateException("Algoritmo RSA indisponível", erro);
        }
    }

    /** Enviada ao cliente; a chave privada nunca sai do servidor. */
    public PublicKey getChavePublica() {
        return parDeChaves.getPublic();
    }

    public String decifrar(byte[] senhaCifrada) throws ChatException {
        try {
            Cipher cifra = Cipher.getInstance(ServicoChat.CIFRA_SENHA);
            cifra.init(Cipher.DECRYPT_MODE, parDeChaves.getPrivate());
            return new String(cifra.doFinal(senhaCifrada), StandardCharsets.UTF_8);
        } catch (GeneralSecurityException erro) {
            throw new ChatException("Não foi possível ler a senha");
        }
    }
}
