package whatsut.comum.dto;

import java.io.Serializable;

/** Pedido para entrar em um grupo; quem decide é o admin. */
public class PedidoEntrada implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String grupo;
    private final String solicitante;

    public PedidoEntrada(String grupo, String solicitante) {
        this.grupo = grupo;
        this.solicitante = solicitante;
    }

    public String getGrupo() {
        return grupo;
    }

    public String getSolicitante() {
        return solicitante;
    }

    /** Texto mostrado na lista de pedidos da tela do admin. */
    @Override
    public String toString() {
        return solicitante;
    }
}
