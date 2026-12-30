package com.samuelcuero.saborespacifico.dto;

import jakarta.validation.constraints.Size;

public class ItemPedidoFormDTO {

    private Long platoId;

    private Integer cantidad = 1;

    @Size(max = 200, message = "Las notas del ítem no pueden superar 200 caracteres")
    private String notas;

    public ItemPedidoFormDTO() {
    }

    public ItemPedidoFormDTO(Long platoId, Integer cantidad, String notas) {
        this.platoId = platoId;
        this.cantidad = cantidad;
        this.notas = notas;
    }

    public Long getPlatoId() {
        return platoId;
    }

    public void setPlatoId(Long platoId) {
        this.platoId = platoId;
    }

    public Integer getCantidad() {
        return cantidad;
    }

    public void setCantidad(Integer cantidad) {
        this.cantidad = cantidad;
    }

    public String getNotas() {
        return notas;
    }

    public void setNotas(String notas) {
        this.notas = notas;
    }
}
