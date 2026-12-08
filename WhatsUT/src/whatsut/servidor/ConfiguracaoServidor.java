package whatsut.servidor;

import whatsut.comum.ServicoChat;

/** Configurações do servidor ajustáveis pela tela. */
public class ConfiguracaoServidor {

    private static final long LIMITE_PADRAO_ARQUIVO_BYTES = 5L * 1024 * 1024;

    private int porta = ServicoChat.PORTA_PADRAO;
    // Vazio: o RMI escolhe o endereço sozinho. Em máquinas com várias placas de rede, informe o IP certo.
    private String ip = "";
    // volatile: a tela altera o valor numa thread e os gerenciadores o leem em outras.
    private volatile long limiteArquivoBytes = LIMITE_PADRAO_ARQUIVO_BYTES;

    public int getPorta() {
        return porta;
    }

    public void setPorta(int porta) {
        this.porta = porta;
    }

    public String getIp() {
        return ip;
    }

    public void setIp(String ip) {
        this.ip = ip.trim();
    }

    public long getLimiteArquivoBytes() {
        return limiteArquivoBytes;
    }

    public void setLimiteArquivoBytes(long limiteArquivoBytes) {
        this.limiteArquivoBytes = limiteArquivoBytes;
    }
}
