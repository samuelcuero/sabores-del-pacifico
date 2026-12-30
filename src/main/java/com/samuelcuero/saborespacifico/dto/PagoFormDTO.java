package com.samuelcuero.saborespacifico.dto;

import com.samuelcuero.saborespacifico.model.enums.MetodoPago;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public class PagoFormDTO {

    @NotNull(message = "El identificador del pedido es obligatorio")
    private Long pedidoId;

    @NotNull(message = "Debe seleccionar el método de pago")
    private MetodoPago metodoPago = MetodoPago.EFECTIVO;

    @NotNull(message = "El monto recibido es obligatorio")
    @DecimalMin(value = "0.01", message = "El monto recibido debe ser mayor a cero")
    @Digits(integer = 10, fraction = 2, message = "Formato de importe inválido")
    private BigDecimal montoRecibido;

    @Size(max = 250, message = "Las observaciones no pueden superar 250 caracteres")
    private String observaciones;

    public Long getPedidoId() {
        return pedidoId;
    }

    public void setPedidoId(Long pedidoId) {
        this.pedidoId = pedidoId;
    }

    public MetodoPago getMetodoPago() {
        return metodoPago;
    }

    public void setMetodoPago(MetodoPago metodoPago) {
        this.metodoPago = metodoPago;
    }

    public BigDecimal getMontoRecibido() {
        return montoRecibido;
    }

    public void setMontoRecibido(BigDecimal montoRecibido) {
        this.montoRecibido = montoRecibido;
    }

    public String getObservaciones() {
        return observaciones;
    }

    public void setObservaciones(String observaciones) {
        this.observaciones = observaciones;
    }
}
