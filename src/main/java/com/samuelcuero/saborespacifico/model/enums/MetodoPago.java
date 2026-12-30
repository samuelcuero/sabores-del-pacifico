package com.samuelcuero.saborespacifico.model.enums;

public enum MetodoPago {
    EFECTIVO("Efectivo"),
    TARJETA("Tarjeta Débito / Crédito"),
    TRANSFERENCIA("Transferencia / Nequi / PSE");

    private final String etiqueta;

    MetodoPago(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
