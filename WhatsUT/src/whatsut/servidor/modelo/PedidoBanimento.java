package whatsut.servidor.modelo;

/** Pedido de banimento do aplicativo; quem decide é o operador, na tela do servidor. */
public class PedidoBanimento {

    private final String solicitante;
    private final String alvo;
    private final String motivo;

    public PedidoBanimento(String solicitante, String alvo, String motivo) {
        this.solicitante = solicitante;
        this.alvo = alvo;
        this.motivo = motivo;
    }

    public String getSolicitante() {
        return solicitante;
    }

    public String getAlvo() {
        return alvo;
    }

    public String getMotivo() {
        return motivo;
    }
}
