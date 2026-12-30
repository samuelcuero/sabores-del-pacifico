package com.samuelcuero.saborespacifico.repository;

import com.samuelcuero.saborespacifico.model.entity.Mesa;
import com.samuelcuero.saborespacifico.model.enums.EstadoMesa;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface MesaRepository extends JpaRepository<Mesa, Long> {

    Optional<Mesa> findByCodigoIgnoreCase(String codigo);

    List<Mesa> findAllByOrderByCodigoAsc();

    List<Mesa> findByActivaTrueOrderByCodigoAsc();

    List<Mesa> findByActivaTrueAndEstadoInOrderByCodigoAsc(Collection<EstadoMesa> estados);

    long countByActivaTrueAndEstado(EstadoMesa estado);
}
