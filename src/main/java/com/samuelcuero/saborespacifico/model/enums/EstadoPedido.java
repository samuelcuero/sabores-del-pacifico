package com.samuelcuero.saborespacifico.model.enums;

public enum EstadoPedido {
    RECIBIDO("Recibido", "secondary"),
    EN_PREPARACION("En Preparación", "warning"),
    LISTO("Listo para Entregar", "info"),
    ENTREGADO("Entregado", "primary"),
    PAGADO("Pagado", "success"),
    CANCELADO("Cancelado", "danger");

    private final String etiqueta;
    private final String badgeColor;

    EstadoPedido(String etiqueta, String badgeColor) {
        this.etiqueta = etiqueta;
        this.badgeColor = badgeColor;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    public String getBadgeColor() {
        return badgeColor;
    }

    public boolean puedeTransicionarA(EstadoPedido destino) {
        if (destino == null || this == destino) {
            return false;
        }
        return switch (this) {
            case RECIBIDO -> destino == EN_PREPARACION || destino == CANCELADO;
            case EN_PREPARACION -> destino == LISTO || destino == CANCELADO;
            case LISTO -> destino == ENTREGADO;
            case ENTREGADO -> destino == PAGADO;
            case PAGADO, CANCELADO -> false;
        };
    }

    public boolean esActivo() {
        return this == RECIBIDO || this == EN_PREPARACION || this == LISTO || this == ENTREGADO;
    }
}
