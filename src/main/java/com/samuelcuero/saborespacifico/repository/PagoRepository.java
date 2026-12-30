package com.samuelcuero.saborespacifico.repository;

import com.samuelcuero.saborespacifico.model.entity.Pago;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface PagoRepository extends JpaRepository<Pago, Long> {

    @EntityGraph(attributePaths = {"pedido", "pedido.cliente", "pedido.mesa", "registradoPor"})
    Optional<Pago> findDetalleById(Long id);

    @EntityGraph(attributePaths = {"pedido", "pedido.cliente", "pedido.mesa", "registradoPor"})
    Optional<Pago> findByPedidoId(Long pedidoId);

    boolean existsByPedidoId(Long pedidoId);

    @EntityGraph(attributePaths = {"pedido", "pedido.cliente", "pedido.mesa", "registradoPor"})
    List<Pago> findByFechaPagoBetweenOrderByFechaPagoDesc(LocalDateTime desde, LocalDateTime hasta);

    @EntityGraph(attributePaths = {"pedido", "pedido.cliente", "pedido.mesa", "registradoPor"})
    List<Pago> findAllByOrderByFechaPagoDesc();
}
