package whatsut.comum.dto;

import java.io.Serializable;

/** Arquivo completo: o byte[] é serializado junto e viaja inteiro em uma única chamada RMI. */
public class Arquivo implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String nome;
    private final byte[] conteudo;

    public Arquivo(String nome, byte[] conteudo) {
        this.nome = nome;
        this.conteudo = conteudo;
    }

    public String getNome() {
        return nome;
    }

    public byte[] getConteudo() {
        return conteudo;
    }

    public long getTamanho() {
        return conteudo.length;
    }
}
