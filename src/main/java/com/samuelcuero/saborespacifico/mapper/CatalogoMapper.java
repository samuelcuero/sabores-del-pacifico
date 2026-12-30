package com.samuelcuero.saborespacifico.mapper;

import com.samuelcuero.saborespacifico.dto.CategoriaFormDTO;
import com.samuelcuero.saborespacifico.dto.MesaFormDTO;
import com.samuelcuero.saborespacifico.dto.PlatoFormDTO;
import com.samuelcuero.saborespacifico.model.entity.Categoria;
import com.samuelcuero.saborespacifico.model.entity.Mesa;
import com.samuelcuero.saborespacifico.model.entity.Plato;
import org.springframework.stereotype.Component;

@Component
public class CatalogoMapper {

    public CategoriaFormDTO toCategoriaForm(Categoria entidad) {
        CategoriaFormDTO dto = new CategoriaFormDTO();
        dto.setId(entidad.getId());
        dto.setNombre(entidad.getNombre());
        dto.setDescripcion(entidad.getDescripcion());
        dto.setOrdenVisual(entidad.getOrdenVisual());
        dto.setActiva(entidad.isActiva());
        return dto;
    }

    public void actualizarCategoria(Categoria entidad, CategoriaFormDTO dto) {
        entidad.setNombre(dto.getNombre().trim());
        entidad.setDescripcion(dto.getDescripcion() != null ? dto.getDescripcion().trim() : null);
        entidad.setOrdenVisual(dto.getOrdenVisual());
        entidad.setActiva(dto.isActiva());
    }

    public PlatoFormDTO toPlatoForm(Plato entidad) {
        PlatoFormDTO dto = new PlatoFormDTO();
        dto.setId(entidad.getId());
        dto.setCategoriaId(entidad.getCategoria() != null ? entidad.getCategoria().getId() : null);
        dto.setCodigo(entidad.getCodigo());
        dto.setNombre(entidad.getNombre());
        dto.setDescripcion(entidad.getDescripcion());
        dto.setPrecio(entidad.getPrecio());
        dto.setStock(entidad.getStock());
        dto.setStockMinimo(entidad.getStockMinimo());
        dto.setTiempoPreparacionMin(entidad.getTiempoPreparacionMin());
        dto.setDisponible(entidad.isDisponible());
        return dto;
    }

    public void actualizarPlato(Plato entidad, PlatoFormDTO dto, Categoria categoria) {
        entidad.setCategoria(categoria);
        entidad.setCodigo(dto.getCodigo().trim().toUpperCase());
        entidad.setNombre(dto.getNombre().trim());
        entidad.setDescripcion(dto.getDescripcion() != null ? dto.getDescripcion().trim() : null);
        entidad.setPrecio(dto.getPrecio());
        entidad.setStock(dto.getStock());
        entidad.setStockMinimo(dto.getStockMinimo());
        entidad.setTiempoPreparacionMin(dto.getTiempoPreparacionMin());
        entidad.setDisponible(dto.isDisponible());
    }

    public MesaFormDTO toMesaForm(Mesa entidad) {
        MesaFormDTO dto = new MesaFormDTO();
        dto.setId(entidad.getId());
        dto.setCodigo(entidad.getCodigo());
        dto.setCapacidad(entidad.getCapacidad());
        dto.setUbicacion(entidad.getUbicacion());
        dto.setEstado(entidad.getEstado());
        dto.setActiva(entidad.isActiva());
        return dto;
    }

    public void actualizarMesa(Mesa entidad, MesaFormDTO dto) {
        entidad.setCodigo(dto.getCodigo().trim().toUpperCase());
        entidad.setCapacidad(dto.getCapacidad());
        entidad.setUbicacion(dto.getUbicacion().trim());
        entidad.setEstado(dto.getEstado());
        entidad.setActiva(dto.isActiva());
    }
}
