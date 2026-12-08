package whatsut.cliente.rede;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.PublicKey;

import javax.crypto.Cipher;

import whatsut.comum.ServicoChat;

/** Cifra a senha com a chave pública do servidor: só ele, com a chave privada, consegue ler. */
public class CifraSenha {

    public static byte[] cifrar(String senha, PublicKey chavePublica) {
        try {
            Cipher cifra = Cipher.getInstance(ServicoChat.CIFRA_SENHA);
            cifra.init(Cipher.ENCRYPT_MODE, chavePublica);
            return cifra.doFinal(senha.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException erro) {
            // Não deveria acontecer: o algoritmo faz parte do JDK e a chave veio do servidor.
            throw new IllegalStateException("Não foi possível cifrar a senha", erro);
        }
    }
}
