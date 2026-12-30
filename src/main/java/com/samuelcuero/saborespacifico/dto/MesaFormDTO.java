package com.samuelcuero.saborespacifico.dto;

import com.samuelcuero.saborespacifico.model.enums.EstadoMesa;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class MesaFormDTO {

    private Long id;

    @NotBlank(message = "El código de la mesa es obligatorio")
    @Size(min = 2, max = 20, message = "El código debe tener entre 2 y 20 caracteres")
    private String codigo;

    @NotNull(message = "La capacidad de personas es obligatoria")
    @Min(value = 1, message = "La capacidad mínima es de 1 persona")
    @Max(value = 30, message = "La capacidad máxima por mesa es de 30 personas")
    private Integer capacidad = 4;

    @NotBlank(message = "La ubicación es obligatoria")
    @Size(min = 3, max = 80, message = "La ubicación debe tener entre 3 y 80 caracteres")
    private String ubicacion;

    @NotNull(message = "Debe seleccionar el estado de la mesa")
    private EstadoMesa estado = EstadoMesa.DISPONIBLE;

    private boolean activa = true;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCodigo() {
        return codigo;
    }

    public void setCodigo(String codigo) {
        this.codigo = codigo;
    }

    public Integer getCapacidad() {
        return capacidad;
    }

    public void setCapacidad(Integer capacidad) {
        this.capacidad = capacidad;
    }

    public String getUbicacion() {
        return ubicacion;
    }

    public void setUbicacion(String ubicacion) {
        this.ubicacion = ubicacion;
    }

    public EstadoMesa getEstado() {
        return estado;
    }

    public void setEstado(EstadoMesa estado) {
        this.estado = estado;
    }

    public boolean isActiva() {
        return activa;
    }

    public void setActiva(boolean activa) {
        this.activa = activa;
    }
}
