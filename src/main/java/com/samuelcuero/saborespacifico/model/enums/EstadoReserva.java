package com.samuelcuero.saborespacifico.model.enums;

public enum EstadoReserva {
    PENDIENTE("Pendiente", "warning"),
    CONFIRMADA("Confirmada", "info"),
    CUMPLIDA("Cumplida", "success"),
    CANCELADA("Cancelada", "secondary");

    private final String etiqueta;
    private final String badgeColor;

    EstadoReserva(String etiqueta, String badgeColor) {
        this.etiqueta = etiqueta;
        this.badgeColor = badgeColor;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    public String getBadgeColor() {
        return badgeColor;
    }
}
