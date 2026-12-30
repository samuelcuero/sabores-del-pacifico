package com.samuelcuero.saborespacifico.dto;

import java.math.BigDecimal;

public class ResumenDashboardDTO {

    private long mesasDisponibles;
    private long mesasOcupadas;
    private long reservasHoy;
    private long pedidosActivos;
    private long pedidosEnCocina;
    private long domiciliosPendientes;
    private long platosStockBajo;
    private BigDecimal ventasHoy = BigDecimal.ZERO;

    public long getMesasDisponibles() {
        return mesasDisponibles;
    }

    public void setMesasDisponibles(long mesasDisponibles) {
        this.mesasDisponibles = mesasDisponibles;
    }

    public long getMesasOcupadas() {
        return mesasOcupadas;
    }

    public void setMesasOcupadas(long mesasOcupadas) {
        this.mesasOcupadas = mesasOcupadas;
    }

    public long getReservasHoy() {
        return reservasHoy;
    }

    public void setReservasHoy(long reservasHoy) {
        this.reservasHoy = reservasHoy;
    }

    public long getPedidosActivos() {
        return pedidosActivos;
    }

    public void setPedidosActivos(long pedidosActivos) {
        this.pedidosActivos = pedidosActivos;
    }

    public long getPedidosEnCocina() {
        return pedidosEnCocina;
    }

    public void setPedidosEnCocina(long pedidosEnCocina) {
        this.pedidosEnCocina = pedidosEnCocina;
    }

    public long getDomiciliosPendientes() {
        return domiciliosPendientes;
    }

    public void setDomiciliosPendientes(long domiciliosPendientes) {
        this.domiciliosPendientes = domiciliosPendientes;
    }

    public long getPlatosStockBajo() {
        return platosStockBajo;
    }

    public void setPlatosStockBajo(long platosStockBajo) {
        this.platosStockBajo = platosStockBajo;
    }

    public BigDecimal getVentasHoy() {
        return ventasHoy;
    }

    public void setVentasHoy(BigDecimal ventasHoy) {
        this.ventasHoy = ventasHoy;
    }
}
