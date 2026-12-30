package com.samuelcuero.saborespacifico.repository;

import com.samuelcuero.saborespacifico.dto.PlatoMasVendidoDTO;
import com.samuelcuero.saborespacifico.model.entity.DetallePedido;
import com.samuelcuero.saborespacifico.model.enums.EstadoPedido;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface DetallePedidoRepository extends JpaRepository<DetallePedido, Long> {

    boolean existsByPlatoId(Long platoId);

    @Query("""
            SELECT new com.samuelcuero.saborespacifico.dto.PlatoMasVendidoDTO(
                pl.id,
                pl.codigo,
                pl.nombre,
                cat.nombre,
                SUM(d.cantidad),
                SUM(d.subtotal)
            )
            FROM DetallePedido d
            JOIN d.pedido pe
            JOIN d.plato pl
            JOIN pl.categoria cat
            WHERE pe.estado IN :estadosValidos
              AND pe.fechaCreacion >= :desde
              AND pe.fechaCreacion <= :hasta
            GROUP BY pl.id, pl.codigo, pl.nombre, cat.nombre
            ORDER BY SUM(d.cantidad) DESC, SUM(d.subtotal) DESC
            """)
    List<PlatoMasVendidoDTO> obtenerPlatosMasVendidos(@Param("estadosValidos") Collection<EstadoPedido> estadosValidos,
                                                      @Param("desde") LocalDateTime desde,
                                                      @Param("hasta") LocalDateTime hasta);
}
