package servidor;

// Pedido de banimento da aplicação, que espera a decisão do operador na tela do servidor.
public class PedidoBanimento {

    private final String solicitante;
    private final String alvo;
    private final String motivo;

    // Cria-se o pedido com quem pediu, contra quem e o motivo.
    public PedidoBanimento(String solicitante, String alvo, String motivo) {
        this.solicitante = solicitante;
        this.alvo = alvo;
        this.motivo = motivo;
    }

    // Devolve-se quem fez o pedido.
    public String getSolicitante() {
        return solicitante;
    }

    // Devolve-se quem pode ser banido.
    public String getAlvo() {
        return alvo;
    }

    // Devolve-se o motivo informado.
    public String getMotivo() {
        return motivo;
    }

    // Monta-se a linha mostrada na lista de pedidos da tela do servidor.
    @Override
    public String toString() {
        return solicitante + " pede o banimento de " + alvo + ": " + motivo;
    }
}
