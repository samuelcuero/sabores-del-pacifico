package com.samuelcuero.saborespacifico.dto;

import java.math.BigDecimal;

public class PlatoMasVendidoDTO {

    private Long platoId;
    private String codigo;
    private String nombrePlato;
    private String nombreCategoria;
    private Long unidadesVendidas;
    private BigDecimal ingresosGenerados;

    public PlatoMasVendidoDTO(Long platoId,
                              String codigo,
                              String nombrePlato,
                              String nombreCategoria,
                              Long unidadesVendidas,
                              BigDecimal ingresosGenerados) {
        this.platoId = platoId;
        this.codigo = codigo;
        this.nombrePlato = nombrePlato;
        this.nombreCategoria = nombreCategoria;
        this.unidadesVendidas = unidadesVendidas != null ? unidadesVendidas : 0L;
        this.ingresosGenerados = ingresosGenerados != null ? ingresosGenerados : BigDecimal.ZERO;
    }

    public Long getPlatoId() {
        return platoId;
    }

    public String getCodigo() {
        return codigo;
    }

    public String getNombrePlato() {
        return nombrePlato;
    }

    public String getNombreCategoria() {
        return nombreCategoria;
    }

    public Long getUnidadesVendidas() {
        return unidadesVendidas;
    }

    public BigDecimal getIngresosGenerados() {
        return ingresosGenerados;
    }
}
