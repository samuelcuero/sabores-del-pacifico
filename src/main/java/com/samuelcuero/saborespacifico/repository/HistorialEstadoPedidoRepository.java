package com.samuelcuero.saborespacifico.repository;

import com.samuelcuero.saborespacifico.model.entity.HistorialEstadoPedido;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface HistorialEstadoPedidoRepository extends JpaRepository<HistorialEstadoPedido, Long> {

    @EntityGraph(attributePaths = {"usuario"})
    List<HistorialEstadoPedido> findByPedidoIdOrderByFechaCambioAsc(Long pedidoId);
}
