package com.samuelcuero.saborespacifico.repository;

import com.samuelcuero.saborespacifico.model.entity.Cliente;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ClienteRepository extends JpaRepository<Cliente, Long> {

    @EntityGraph(attributePaths = {"usuario"})
    Optional<Cliente> findWithUsuarioById(Long id);

    @EntityGraph(attributePaths = {"usuario"})
    Optional<Cliente> findByUsuarioId(Long usuarioId);

    Optional<Cliente> findByDocumentoIgnoreCase(String documento);

    Optional<Cliente> findByEmailIgnoreCase(String email);

    boolean existsByDocumentoIgnoreCase(String documento);

    boolean existsByEmailIgnoreCase(String email);

    @EntityGraph(attributePaths = {"usuario"})
    List<Cliente> findByActivoTrueOrderByNombreCompletoAsc();

    @EntityGraph(attributePaths = {"usuario"})
    @Query("""
            SELECT c FROM Cliente c
            WHERE (:filtro IS NULL OR :filtro = ''
                   OR LOWER(c.nombreCompleto) LIKE LOWER(CONCAT('%', :filtro, '%'))
                   OR LOWER(c.documento) LIKE LOWER(CONCAT('%', :filtro, '%'))
                   OR LOWER(c.email) LIKE LOWER(CONCAT('%', :filtro, '%'))
                   OR LOWER(c.telefono) LIKE LOWER(CONCAT('%', :filtro, '%')))
            ORDER BY c.activo DESC, c.nombreCompleto ASC
            """)
    List<Cliente> buscarPorFiltro(@Param("filtro") String filtro);
}
