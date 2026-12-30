package com.samuelcuero.saborespacifico.repository;

import com.samuelcuero.saborespacifico.model.entity.Plato;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PlatoRepository extends JpaRepository<Plato, Long> {

    @EntityGraph(attributePaths = {"categoria"})
    Optional<Plato> findWithCategoriaById(Long id);

    Optional<Plato> findByCodigoIgnoreCase(String codigo);

    Optional<Plato> findByNombreIgnoreCase(String nombre);

    boolean existsByCategoriaId(Long categoriaId);

    @EntityGraph(attributePaths = {"categoria"})
    @Query("""
            SELECT p FROM Plato p
            JOIN p.categoria c
            WHERE (:texto IS NULL OR :texto = ''
                   OR LOWER(p.nombre) LIKE LOWER(CONCAT('%', :texto, '%'))
                   OR LOWER(p.codigo) LIKE LOWER(CONCAT('%', :texto, '%'))
                   OR LOWER(COALESCE(p.descripcion, '')) LIKE LOWER(CONCAT('%', :texto, '%')))
              AND (:categoriaId IS NULL OR c.id = :categoriaId)
              AND (:soloDisponibles = false OR (p.disponible = true AND c.activa = true))
            ORDER BY c.ordenVisual ASC, p.nombre ASC
            """)
    List<Plato> buscarPorFiltros(@Param("texto") String texto,
                                 @Param("categoriaId") Long categoriaId,
                                 @Param("soloDisponibles") boolean soloDisponibles);

    @EntityGraph(attributePaths = {"categoria"})
    @Query("""
            SELECT p FROM Plato p
            JOIN p.categoria c
            WHERE p.disponible = true AND c.activa = true AND p.stock > 0
            ORDER BY c.ordenVisual ASC, p.nombre ASC
            """)
    List<Plato> listarDisponiblesConStock();

    @Query("SELECT COUNT(p) FROM Plato p WHERE p.disponible = true AND p.stock <= p.stockMinimo")
    long contarConStockBajo();
}
