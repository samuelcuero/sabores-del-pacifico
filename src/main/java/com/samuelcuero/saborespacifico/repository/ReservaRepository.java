package com.samuelcuero.saborespacifico.repository;

import com.samuelcuero.saborespacifico.model.entity.Reserva;
import com.samuelcuero.saborespacifico.model.enums.EstadoReserva;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ReservaRepository extends JpaRepository<Reserva, Long> {

    @EntityGraph(attributePaths = {"cliente", "mesa", "registradoPor"})
    Optional<Reserva> findDetalleById(Long id);

    boolean existsByMesaId(Long mesaId);

    @EntityGraph(attributePaths = {"cliente", "mesa", "registradoPor"})
    @Query("""
            SELECT r FROM Reserva r
            WHERE (:fecha IS NULL OR r.fechaReserva = :fecha)
              AND (:estado IS NULL OR r.estado = :estado)
              AND (:clienteId IS NULL OR r.cliente.id = :clienteId)
            ORDER BY r.fechaReserva DESC, r.horaReserva ASC
            """)
    List<Reserva> buscarPorFiltros(@Param("fecha") LocalDate fecha,
                                   @Param("estado") EstadoReserva estado,
                                   @Param("clienteId") Long clienteId);

    @Query("""
            SELECT r FROM Reserva r
            WHERE r.mesa.id = :mesaId
              AND r.fechaReserva = :fechaReserva
              AND r.estado IN :estadosActivos
            """)
    List<Reserva> buscarActivasPorMesaYFecha(@Param("mesaId") Long mesaId,
                                             @Param("fechaReserva") LocalDate fechaReserva,
                                             @Param("estadosActivos") Collection<EstadoReserva> estadosActivos);

    long countByFechaReservaAndEstadoIn(LocalDate fecha, Collection<EstadoReserva> estados);
}
