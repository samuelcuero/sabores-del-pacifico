package com.samuelcuero.saborespacifico.service;

import com.samuelcuero.saborespacifico.dto.PlatoFormDTO;
import com.samuelcuero.saborespacifico.exception.RecursoNoEncontradoException;
import com.samuelcuero.saborespacifico.exception.ReglaNegocioException;
import com.samuelcuero.saborespacifico.mapper.CatalogoMapper;
import com.samuelcuero.saborespacifico.model.entity.Categoria;
import com.samuelcuero.saborespacifico.model.entity.Plato;
import com.samuelcuero.saborespacifico.repository.CategoriaRepository;
import com.samuelcuero.saborespacifico.repository.DetallePedidoRepository;
import com.samuelcuero.saborespacifico.repository.PlatoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class PlatoService {

    private final PlatoRepository platoRepository;
    private final CategoriaRepository categoriaRepository;
    private final DetallePedidoRepository detallePedidoRepository;
    private final CatalogoMapper mapper;

    public PlatoService(PlatoRepository platoRepository,
                        CategoriaRepository categoriaRepository,
                        DetallePedidoRepository detallePedidoRepository,
                        CatalogoMapper mapper) {
        this.platoRepository = platoRepository;
        this.categoriaRepository = categoriaRepository;
        this.detallePedidoRepository = detallePedidoRepository;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public List<Plato> buscar(String texto, Long categoriaId, boolean soloDisponibles) {
        return platoRepository.buscarPorFiltros(texto, categoriaId, soloDisponibles);
    }

    @Transactional(readOnly = true)
    public List<Plato> listarDisponiblesConStock() {
        return platoRepository.listarDisponiblesConStock();
    }

    @Transactional(readOnly = true)
    public Plato obtenerPorId(Long id) {
        return platoRepository.findWithCategoriaById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No se encontró el plato con ID " + id));
    }

    @Transactional
    public Plato guardar(PlatoFormDTO dto) {
        Categoria categoria = categoriaRepository.findById(dto.getCategoriaId())
                .orElseThrow(() -> new ReglaNegocioException("categoriaId", "La categoría seleccionada no existe"));

        String codigo = dto.getCodigo().trim().toUpperCase();
        String nombre = dto.getNombre().trim();

        platoRepository.findByCodigoIgnoreCase(codigo)
                .filter(existente -> !existente.getId().equals(dto.getId()))
                .ifPresent(p -> {
                    throw new ReglaNegocioException("codigo", "Ya existe un plato con el código '" + codigo + "'");
                });

        platoRepository.findByNombreIgnoreCase(nombre)
                .filter(existente -> !existente.getId().equals(dto.getId()))
                .ifPresent(p -> {
                    throw new ReglaNegocioException("nombre", "Ya existe un plato con el nombre '" + nombre + "'");
                });

        Plato entidad = dto.getId() == null ? new Plato() : obtenerPorId(dto.getId());
        mapper.actualizarPlato(entidad, dto, categoria);
        return platoRepository.save(entidad);
    }

    @Transactional
    public String eliminarOAlternarDisponibilidad(Long id) {
        Plato plato = obtenerPorId(id);
        if (detallePedidoRepository.existsByPlatoId(id)) {
            plato.setDisponible(!plato.isDisponible());
            platoRepository.save(plato);
            return plato.isDisponible()
                    ? "Plato habilitado nuevamente en la carta."
                    : "El plato registra ventas históricas; se marcó como no disponible para conservar la integridad contable.";
        }
        platoRepository.delete(plato);
        return "Plato eliminado definitivamente del catálogo.";
    }
}
