package com.samuelcuero.saborespacifico.model.enums;

public enum TipoPedido {
    MESA("Atención en Mesa", "primary"),
    DOMICILIO("Domicilio", "info");

    private final String etiqueta;
    private final String badgeColor;

    TipoPedido(String etiqueta, String badgeColor) {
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
