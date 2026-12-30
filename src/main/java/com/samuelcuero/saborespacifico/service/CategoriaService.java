package com.samuelcuero.saborespacifico.service;

import com.samuelcuero.saborespacifico.dto.CategoriaFormDTO;
import com.samuelcuero.saborespacifico.exception.RecursoNoEncontradoException;
import com.samuelcuero.saborespacifico.exception.ReglaNegocioException;
import com.samuelcuero.saborespacifico.mapper.CatalogoMapper;
import com.samuelcuero.saborespacifico.model.entity.Categoria;
import com.samuelcuero.saborespacifico.repository.CategoriaRepository;
import com.samuelcuero.saborespacifico.repository.PlatoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CategoriaService {

    private final CategoriaRepository categoriaRepository;
    private final PlatoRepository platoRepository;
    private final CatalogoMapper mapper;

    public CategoriaService(CategoriaRepository categoriaRepository,
                            PlatoRepository platoRepository,
                            CatalogoMapper mapper) {
        this.categoriaRepository = categoriaRepository;
        this.platoRepository = platoRepository;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public List<Categoria> listarTodas() {
        return categoriaRepository.findAllByOrderByOrdenVisualAscNombreAsc();
    }

    @Transactional(readOnly = true)
    public List<Categoria> listarActivas() {
        return categoriaRepository.findByActivaTrueOrderByOrdenVisualAscNombreAsc();
    }

    @Transactional(readOnly = true)
    public Categoria obtenerPorId(Long id) {
        return categoriaRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No se encontró la categoría con ID " + id));
    }

    @Transactional
    public Categoria guardar(CategoriaFormDTO dto) {
        String nombre = dto.getNombre().trim();
        categoriaRepository.findByNombreIgnoreCase(nombre)
                .filter(existente -> !existente.getId().equals(dto.getId()))
                .ifPresent(c -> {
                    throw new ReglaNegocioException("nombre", "Ya existe una categoría con el nombre '" + nombre + "'");
                });

        Categoria entidad = dto.getId() == null ? new Categoria() : obtenerPorId(dto.getId());
        mapper.actualizarCategoria(entidad, dto);
        return categoriaRepository.save(entidad);
    }

    @Transactional
    public String eliminarOAlternarEstado(Long id) {
        Categoria categoria = obtenerPorId(id);
        if (platoRepository.existsByCategoriaId(id)) {
            categoria.setActiva(!categoria.isActiva());
            categoriaRepository.save(categoria);
            return categoria.isActiva()
                    ? "Categoría reactivada correctamente."
                    : "La categoría tiene platos asociados; se desactivó lógicamente para preservar el historial.";
        }
        categoriaRepository.delete(categoria);
        return "Categoría eliminada correctamente.";
    }
}
