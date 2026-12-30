package com.samuelcuero.saborespacifico.service;

import com.samuelcuero.saborespacifico.dto.MesaFormDTO;
import com.samuelcuero.saborespacifico.exception.RecursoNoEncontradoException;
import com.samuelcuero.saborespacifico.exception.ReglaNegocioException;
import com.samuelcuero.saborespacifico.mapper.CatalogoMapper;
import com.samuelcuero.saborespacifico.model.entity.Mesa;
import com.samuelcuero.saborespacifico.model.enums.EstadoMesa;
import com.samuelcuero.saborespacifico.model.enums.EstadoPedido;
import com.samuelcuero.saborespacifico.repository.MesaRepository;
import com.samuelcuero.saborespacifico.repository.PedidoRepository;
import com.samuelcuero.saborespacifico.repository.ReservaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

@Service
public class MesaService {

    private static final Set<EstadoPedido> ESTADOS_PEDIDO_ACTIVO = EnumSet.of(
            EstadoPedido.RECIBIDO,
            EstadoPedido.EN_PREPARACION,
            EstadoPedido.LISTO,
            EstadoPedido.ENTREGADO
    );

    private final MesaRepository mesaRepository;
    private final PedidoRepository pedidoRepository;
    private final ReservaRepository reservaRepository;
    private final CatalogoMapper mapper;

    public MesaService(MesaRepository mesaRepository,
                       PedidoRepository pedidoRepository,
                       ReservaRepository reservaRepository,
                       CatalogoMapper mapper) {
        this.mesaRepository = mesaRepository;
        this.pedidoRepository = pedidoRepository;
        this.reservaRepository = reservaRepository;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public List<Mesa> listarTodas() {
        return mesaRepository.findAllByOrderByCodigoAsc();
    }

    @Transactional(readOnly = true)
    public List<Mesa> listarActivas() {
        return mesaRepository.findByActivaTrueOrderByCodigoAsc();
    }

    @Transactional(readOnly = true)
    public List<Mesa> listarDisponiblesParaReserva() {
        return mesaRepository.findByActivaTrueAndEstadoInOrderByCodigoAsc(
                List.of(EstadoMesa.DISPONIBLE, EstadoMesa.RESERVADA, EstadoMesa.OCUPADA)
        );
    }

    @Transactional(readOnly = true)
    public List<Mesa> listarDisponiblesParaPedido() {
        return mesaRepository.findByActivaTrueAndEstadoInOrderByCodigoAsc(
                List.of(EstadoMesa.DISPONIBLE, EstadoMesa.RESERVADA)
        );
    }

    @Transactional(readOnly = true)
    public Mesa obtenerPorId(Long id) {
        return mesaRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No se encontró la mesa con ID " + id));
    }

    @Transactional
    public Mesa guardar(MesaFormDTO dto) {
        String codigo = dto.getCodigo().trim().toUpperCase();
        mesaRepository.findByCodigoIgnoreCase(codigo)
                .filter(existente -> !existente.getId().equals(dto.getId()))
                .ifPresent(m -> {
                    throw new ReglaNegocioException("codigo", "Ya existe una mesa registrada con el código '" + codigo + "'");
                });

        Mesa entidad;
        if (dto.getId() == null) {
            entidad = new Mesa();
        } else {
            entidad = obtenerPorId(dto.getId());
            boolean tienePedidoAbierto = pedidoRepository.existsByMesaIdAndEstadoIn(entidad.getId(), ESTADOS_PEDIDO_ACTIVO);
            if (tienePedidoAbierto && (dto.getEstado() != EstadoMesa.OCUPADA || !dto.isActiva())) {
                throw new ReglaNegocioException("estado",
                        "La mesa " + entidad.getCodigo() + " tiene un pedido activo sin cerrar; no puede liberarse ni desactivarse manualmente.");
            }
        }

        mapper.actualizarMesa(entidad, dto);
        return mesaRepository.save(entidad);
    }

    @Transactional
    public Mesa cambiarEstadoOperativo(Long id, EstadoMesa nuevoEstado) {
        Mesa mesa = obtenerPorId(id);
        boolean tienePedidoAbierto = pedidoRepository.existsByMesaIdAndEstadoIn(mesa.getId(), ESTADOS_PEDIDO_ACTIVO);
        if (tienePedidoAbierto && nuevoEstado != EstadoMesa.OCUPADA) {
            throw new ReglaNegocioException("No se puede cambiar el estado de la mesa " + mesa.getCodigo()
                    + " porque tiene una cuenta activa pendiente de pago o cancelación.");
        }
        mesa.setEstado(nuevoEstado);
        return mesaRepository.save(mesa);
    }

    @Transactional
    public String eliminarOInactivar(Long id) {
        Mesa mesa = obtenerPorId(id);
        if (pedidoRepository.existsByMesaIdAndEstadoIn(id, ESTADOS_PEDIDO_ACTIVO)) {
            throw new ReglaNegocioException("No se puede eliminar ni inactivar una mesa con pedido en curso.");
        }
        if (pedidoRepository.existsByMesaId(id) || reservaRepository.existsByMesaId(id)) {
            mesa.setActiva(!mesa.isActiva());
            mesaRepository.save(mesa);
            return mesa.isActiva()
                    ? "Mesa reactivada exitosamente."
                    : "La mesa tiene reservas o pedidos históricos; se inactivó lógicamente.";
        }
        mesaRepository.delete(mesa);
        return "Mesa eliminada del catálogo.";
    }
}
