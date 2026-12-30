package com.samuelcuero.saborespacifico.service;

import com.samuelcuero.saborespacifico.dto.ReservaFormDTO;
import com.samuelcuero.saborespacifico.exception.RecursoNoEncontradoException;
import com.samuelcuero.saborespacifico.exception.ReglaNegocioException;
import com.samuelcuero.saborespacifico.model.entity.Cliente;
import com.samuelcuero.saborespacifico.model.entity.Mesa;
import com.samuelcuero.saborespacifico.model.entity.Reserva;
import com.samuelcuero.saborespacifico.model.entity.Usuario;
import com.samuelcuero.saborespacifico.model.enums.EstadoMesa;
import com.samuelcuero.saborespacifico.model.enums.EstadoReserva;
import com.samuelcuero.saborespacifico.model.enums.RolUsuario;
import com.samuelcuero.saborespacifico.repository.ClienteRepository;
import com.samuelcuero.saborespacifico.repository.MesaRepository;
import com.samuelcuero.saborespacifico.repository.ReservaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class ReservaService {

    private static final Set<EstadoReserva> ESTADOS_ACTIVOS = EnumSet.of(
            EstadoReserva.PENDIENTE,
            EstadoReserva.CONFIRMADA
    );
    private static final LocalTime HORA_APERTURA = LocalTime.of(11, 0);
    private static final LocalTime HORA_CIERRE_RESERVAS = LocalTime.of(22, 0);

    private final ReservaRepository reservaRepository;
    private final ClienteRepository clienteRepository;
    private final MesaRepository mesaRepository;

    public ReservaService(ReservaRepository reservaRepository,
                          ClienteRepository clienteRepository,
                          MesaRepository mesaRepository) {
        this.reservaRepository = reservaRepository;
        this.clienteRepository = clienteRepository;
        this.mesaRepository = mesaRepository;
    }

    @Transactional(readOnly = true)
    public List<Reserva> buscar(LocalDate fecha, EstadoReserva estado, Long clienteId) {
        return reservaRepository.buscarPorFiltros(fecha, estado, clienteId);
    }

    @Transactional(readOnly = true)
    public Reserva obtenerPorId(Long id) {
        return reservaRepository.findDetalleById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No se encontró la reserva con ID " + id));
    }

    @Transactional
    public Reserva crearReserva(ReservaFormDTO dto, Usuario actor) {
        Cliente cliente;
        if (actor.getRol() == RolUsuario.CLIENTE) {
            cliente = clienteRepository.findByUsuarioId(actor.getId())
                    .orElseThrow(() -> new ReglaNegocioException("Su usuario no tiene una ficha de cliente asociada."));
        } else {
            if (dto.getClienteId() == null) {
                throw new ReglaNegocioException("clienteId", "Debe seleccionar el cliente titular de la reserva");
            }
            cliente = clienteRepository.findById(dto.getClienteId())
                    .orElseThrow(() -> new ReglaNegocioException("clienteId", "El cliente seleccionado no existe"));
        }

        if (!cliente.isActivo()) {
            throw new ReglaNegocioException("El cliente seleccionado se encuentra inactivo");
        }

        Mesa mesa = mesaRepository.findById(dto.getMesaId())
                .orElseThrow(() -> new ReglaNegocioException("mesaId", "La mesa seleccionada no existe"));

        if (!mesa.isActiva() || mesa.getEstado() == EstadoMesa.MANTENIMIENTO) {
            throw new ReglaNegocioException("mesaId", "La mesa " + mesa.getCodigo() + " no está habilitada para reservas");
        }

        if (dto.getNumeroPersonas() > mesa.getCapacidad()) {
            throw new ReglaNegocioException("numeroPersonas",
                    "La mesa " + mesa.getCodigo() + " tiene capacidad máxima para " + mesa.getCapacidad()
                            + " personas (solicitó " + dto.getNumeroPersonas() + ").");
        }

        if (dto.getHoraReserva().isBefore(HORA_APERTURA) || dto.getHoraReserva().isAfter(HORA_CIERRE_RESERVAS)) {
            throw new ReglaNegocioException("horaReserva",
                    "El horario de reservas permitido es entre las 11:00 y las 22:00.");
        }

        LocalDateTime fechaHoraReserva = LocalDateTime.of(dto.getFechaReserva(), dto.getHoraReserva());
        if (fechaHoraReserva.isBefore(LocalDateTime.now().minusMinutes(5))) {
            throw new ReglaNegocioException("horaReserva", "No se pueden registrar reservas en una fecha u hora pasada.");
        }

        List<Reserva> existentes = reservaRepository.buscarActivasPorMesaYFecha(
                mesa.getId(), dto.getFechaReserva(), ESTADOS_ACTIVOS
        );
        for (Reserva r : existentes) {
            long diferenciaMinutos = Math.abs(Duration.between(r.getHoraReserva(), dto.getHoraReserva()).toMinutes());
            if (diferenciaMinutos < 120) {
                throw new ReglaNegocioException("horaReserva",
                        "Conflicto de horario: la mesa " + mesa.getCodigo() + " ya tiene la reserva "
                                + r.getCodigoReserva() + " a las " + r.getHoraReserva() + " (ventana mínima de 2 horas).");
            }
        }

        Reserva reserva = new Reserva();
        reserva.setCodigoReserva(generarCodigoReserva(dto.getFechaReserva()));
        reserva.setCliente(cliente);
        reserva.setMesa(mesa);
        reserva.setRegistradoPor(actor);
        reserva.setFechaReserva(dto.getFechaReserva());
        reserva.setHoraReserva(dto.getHoraReserva());
        reserva.setNumeroPersonas(dto.getNumeroPersonas());
        reserva.setObservaciones(dto.getObservaciones() != null ? dto.getObservaciones().trim() : null);
        reserva.setEstado(actor.getRol() == RolUsuario.CLIENTE ? EstadoReserva.PENDIENTE : EstadoReserva.CONFIRMADA);

        if (dto.getFechaReserva().equals(LocalDate.now()) && mesa.getEstado() == EstadoMesa.DISPONIBLE) {
            mesa.setEstado(EstadoMesa.RESERVADA);
            mesaRepository.save(mesa);
        }

        return reservaRepository.save(reserva);
    }

    @Transactional
    public Reserva confirmarReserva(Long reservaId) {
        Reserva reserva = obtenerPorId(reservaId);
        if (reserva.getEstado() != EstadoReserva.PENDIENTE) {
            throw new ReglaNegocioException("Solo se pueden confirmar reservas en estado PENDIENTE.");
        }
        reserva.setEstado(EstadoReserva.CONFIRMADA);
        if (reserva.getFechaReserva().equals(LocalDate.now())
                && reserva.getMesa().getEstado() == EstadoMesa.DISPONIBLE) {
            reserva.getMesa().setEstado(EstadoMesa.RESERVADA);
            mesaRepository.save(reserva.getMesa());
        }
        return reservaRepository.save(reserva);
    }

    @Transactional
    public Reserva cancelarReserva(Long reservaId, Usuario actor) {
        Reserva reserva = obtenerPorId(reservaId);
        if (actor.getRol() == RolUsuario.CLIENTE) {
            Cliente clienteActor = clienteRepository.findByUsuarioId(actor.getId())
                    .orElseThrow(() -> new ReglaNegocioException("Perfil de cliente no encontrado"));
            if (!reserva.getCliente().getId().equals(clienteActor.getId())) {
                throw new ReglaNegocioException("No tiene permisos para cancelar reservas de otro cliente.");
            }
        }
        if (reserva.getEstado() == EstadoReserva.CUMPLIDA || reserva.getEstado() == EstadoReserva.CANCELADA) {
            throw new ReglaNegocioException("La reserva ya se encuentra " + reserva.getEstado().getEtiqueta().toLowerCase() + ".");
        }
        reserva.setEstado(EstadoReserva.CANCELADA);
        Reserva guardada = reservaRepository.save(reserva);

        Mesa mesa = reserva.getMesa();
        if (mesa.getEstado() == EstadoMesa.RESERVADA) {
            List<Reserva> restantesHoy = reservaRepository.buscarActivasPorMesaYFecha(
                    mesa.getId(), LocalDate.now(), ESTADOS_ACTIVOS
            );
            if (restantesHoy.isEmpty()) {
                mesa.setEstado(EstadoMesa.DISPONIBLE);
                mesaRepository.save(mesa);
            }
        }
        return guardada;
    }

    private String generarCodigoReserva(LocalDate fecha) {
        String sufijo = UUID.randomUUID().toString().substring(0, 5).toUpperCase();
        return "RES-" + fecha.getYear() + "-" + sufijo;
    }
}
