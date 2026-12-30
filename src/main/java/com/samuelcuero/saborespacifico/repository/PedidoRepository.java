package com.samuelcuero.saborespacifico.repository;

import com.samuelcuero.saborespacifico.model.entity.Pedido;
import com.samuelcuero.saborespacifico.model.enums.EstadoPedido;
import com.samuelcuero.saborespacifico.model.enums.TipoPedido;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface PedidoRepository extends JpaRepository<Pedido, Long> {

    @EntityGraph(attributePaths = {
            "cliente", "mesa", "reserva", "mesero", "domiciliario",
            "pago", "pago.registradoPor", "detalles", "detalles.plato", "detalles.plato.categoria"
    })
    Optional<Pedido> findCompletoById(Long id);

    boolean existsByMesaId(Long mesaId);

    boolean existsByMesaIdAndEstadoIn(Long mesaId, Collection<EstadoPedido> estados);

    @EntityGraph(attributePaths = {"cliente", "mesa", "mesero", "domiciliario", "pago"})
    @Query("""
            SELECT p FROM Pedido p
            WHERE (:tipo IS NULL OR p.tipo = :tipo)
              AND (:estado IS NULL OR p.estado = :estado)
              AND (:clienteId IS NULL OR p.cliente.id = :clienteId)
              AND (:domiciliarioId IS NULL OR p.domiciliario.id = :domiciliarioId)
              AND (:desde IS NULL OR p.fechaCreacion >= :desde)
              AND (:hasta IS NULL OR p.fechaCreacion <= :hasta)
            ORDER BY p.fechaCreacion DESC
            """)
    List<Pedido> buscarPorFiltros(@Param("tipo") TipoPedido tipo,
                                  @Param("estado") EstadoPedido estado,
                                  @Param("clienteId") Long clienteId,
                                  @Param("domiciliarioId") Long domiciliarioId,
                                  @Param("desde") LocalDateTime desde,
                                  @Param("hasta") LocalDateTime hasta);

    @EntityGraph(attributePaths = {"cliente", "mesa", "mesero", "detalles", "detalles.plato"})
    @Query("""
            SELECT DISTINCT p FROM Pedido p
            WHERE p.estado IN :estados
            ORDER BY p.fechaCreacion ASC
            """)
    List<Pedido> buscarParaCocina(@Param("estados") Collection<EstadoPedido> estados);

    @EntityGraph(attributePaths = {"cliente", "domiciliario", "pago", "detalles", "detalles.plato"})
    @Query("""
            SELECT DISTINCT p FROM Pedido p
            WHERE p.tipo = com.samuelcuero.saborespacifico.model.enums.TipoPedido.DOMICILIO
              AND (:domiciliarioId IS NULL OR p.domiciliario.id = :domiciliarioId)
              AND (:estado IS NULL OR p.estado = :estado)
            ORDER BY p.fechaCreacion DESC
            """)
    List<Pedido> buscarDomicilios(@Param("domiciliarioId") Long domiciliarioId,
                                  @Param("estado") EstadoPedido estado);

    @EntityGraph(attributePaths = {"pago"})
    @Query("""
            SELECT p FROM Pedido p
            WHERE p.estado = com.samuelcuero.saborespacifico.model.enums.EstadoPedido.PAGADO
              AND p.fechaCierre >= :desde
              AND p.fechaCierre <= :hasta
            ORDER BY p.fechaCierre ASC
            """)
    List<Pedido> buscarPagadosEnRango(@Param("desde") LocalDateTime desde,
                                      @Param("hasta") LocalDateTime hasta);

    long countByEstadoIn(Collection<EstadoPedido> estados);

    long countByTipoAndEstadoIn(TipoPedido tipo, Collection<EstadoPedido> estados);
}
