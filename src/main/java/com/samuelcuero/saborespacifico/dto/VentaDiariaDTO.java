package com.samuelcuero.saborespacifico.dto;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

public class VentaDiariaDTO {

    private LocalDate fecha;
    private long cantidadPedidos;
    private long pedidosMesa;
    private long pedidosDomicilio;
    private BigDecimal totalMesa;
    private BigDecimal totalDomicilio;
    private BigDecimal totalRecaudado;

    public VentaDiariaDTO(LocalDate fecha,
                          long cantidadPedidos,
                          long pedidosMesa,
                          long pedidosDomicilio,
                          BigDecimal totalMesa,
                          BigDecimal totalDomicilio,
                          BigDecimal totalRecaudado) {
        this.fecha = fecha;
        this.cantidadPedidos = cantidadPedidos;
        this.pedidosMesa = pedidosMesa;
        this.pedidosDomicilio = pedidosDomicilio;
        this.totalMesa = totalMesa != null ? totalMesa : BigDecimal.ZERO;
        this.totalDomicilio = totalDomicilio != null ? totalDomicilio : BigDecimal.ZERO;
        this.totalRecaudado = totalRecaudado != null ? totalRecaudado : BigDecimal.ZERO;
    }

    public BigDecimal getTicketPromedio() {
        if (cantidadPedidos <= 0) {
            return BigDecimal.ZERO;
        }
        return totalRecaudado.divide(BigDecimal.valueOf(cantidadPedidos), 2, RoundingMode.HALF_UP);
    }

    public LocalDate getFecha() {
        return fecha;
    }

    public long getCantidadPedidos() {
        return cantidadPedidos;
    }

    public long getPedidosMesa() {
        return pedidosMesa;
    }

    public long getPedidosDomicilio() {
        return pedidosDomicilio;
    }

    public BigDecimal getTotalMesa() {
        return totalMesa;
    }

    public BigDecimal getTotalDomicilio() {
        return totalDomicilio;
    }

    public BigDecimal getTotalRecaudado() {
        return totalRecaudado;
    }
}
