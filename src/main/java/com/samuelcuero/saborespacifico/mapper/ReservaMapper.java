package com.samuelcuero.saborespacifico.mapper;

import com.samuelcuero.saborespacifico.dto.ReservaFormDTO;
import com.samuelcuero.saborespacifico.model.entity.Reserva;
import org.springframework.stereotype.Component;

@Component
public class ReservaMapper {

    public ReservaFormDTO toForm(Reserva reserva) {
        ReservaFormDTO dto = new ReservaFormDTO();
        dto.setId(reserva.getId());
        dto.setClienteId(reserva.getCliente() != null ? reserva.getCliente().getId() : null);
        dto.setMesaId(reserva.getMesa() != null ? reserva.getMesa().getId() : null);
        dto.setFechaReserva(reserva.getFechaReserva());
        dto.setHoraReserva(reserva.getHoraReserva());
        dto.setNumeroPersonas(reserva.getNumeroPersonas());
        dto.setObservaciones(reserva.getObservaciones());
        return dto;
    }
}
