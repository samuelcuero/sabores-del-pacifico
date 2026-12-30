package com.samuelcuero.saborespacifico.dto;

import com.samuelcuero.saborespacifico.model.enums.TipoPedido;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.ArrayList;
import java.util.List;

public class PedidoFormDTO {

    @NotNull(message = "Debe seleccionar el tipo de pedido (Mesa o Domicilio)")
    private TipoPedido tipo = TipoPedido.MESA;

    private Long mesaId;

    private Long clienteId;

    private Long reservaId;

    private Long domiciliarioId;

    @Size(max = 220, message = "La dirección de entrega no puede superar 220 caracteres")
    private String direccionEntrega;

    @Size(max = 30, message = "El teléfono de contacto no puede superar 30 caracteres")
    private String telefonoContacto;

    @Size(max = 350, message = "Las observaciones no pueden superar 350 caracteres")
    private String observaciones;

    @Valid
    private List<ItemPedidoFormDTO> items = new ArrayList<>();

    public void asegurarFilasMinimas(int minimo) {
        while (this.items.size() < minimo) {
            this.items.add(new ItemPedidoFormDTO());
        }
    }

    public TipoPedido getTipo() {
        return tipo;
    }

    public void setTipo(TipoPedido tipo) {
        this.tipo = tipo;
    }

    public Long getMesaId() {
        return mesaId;
    }

    public void setMesaId(Long mesaId) {
        this.mesaId = mesaId;
    }

    public Long getClienteId() {
        return clienteId;
    }

    public void setClienteId(Long clienteId) {
        this.clienteId = clienteId;
    }

    public Long getReservaId() {
        return reservaId;
    }

    public void setReservaId(Long reservaId) {
        this.reservaId = reservaId;
    }

    public Long getDomiciliarioId() {
        return domiciliarioId;
    }

    public void setDomiciliarioId(Long domiciliarioId) {
        this.domiciliarioId = domiciliarioId;
    }

    public String getDireccionEntrega() {
        return direccionEntrega;
    }

    public void setDireccionEntrega(String direccionEntrega) {
        this.direccionEntrega = direccionEntrega;
    }

    public String getTelefonoContacto() {
        return telefonoContacto;
    }

    public void setTelefonoContacto(String telefonoContacto) {
        this.telefonoContacto = telefonoContacto;
    }

    public String getObservaciones() {
        return observaciones;
    }

    public void setObservaciones(String observaciones) {
        this.observaciones = observaciones;
    }

    public List<ItemPedidoFormDTO> getItems() {
        return items;
    }

    public void setItems(List<ItemPedidoFormDTO> items) {
        this.items = items;
    }
}
