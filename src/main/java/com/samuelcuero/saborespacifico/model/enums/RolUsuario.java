package com.samuelcuero.saborespacifico.model.enums;

public enum RolUsuario {
    ADMIN("Administrador"),
    MESERO("Mesero"),
    COCINA("Cocina"),
    DOMICILIARIO("Domiciliario"),
    CLIENTE("Cliente");

    private final String etiqueta;

    RolUsuario(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
