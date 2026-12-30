package com.samuelcuero.saborespacifico.model.enums;

public enum EstadoMesa {
    DISPONIBLE("Disponible", "success"),
    RESERVADA("Reservada", "warning"),
    OCUPADA("Ocupada", "danger"),
    MANTENIMIENTO("Mantenimiento", "secondary");

    private final String etiqueta;
    private final String badgeColor;

    EstadoMesa(String etiqueta, String badgeColor) {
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
