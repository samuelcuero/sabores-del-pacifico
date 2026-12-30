package com.samuelcuero.saborespacifico.service;

import com.samuelcuero.saborespacifico.dto.PagoFormDTO;
import com.samuelcuero.saborespacifico.exception.RecursoNoEncontradoException;
import com.samuelcuero.saborespacifico.exception.ReglaNegocioException;
import com.samuelcuero.saborespacifico.model.entity.Pago;
import com.samuelcuero.saborespacifico.model.entity.Pedido;
import com.samuelcuero.saborespacifico.model.entity.Usuario;
import com.samuelcuero.saborespacifico.model.enums.EstadoPedido;
import com.samuelcuero.saborespacifico.model.enums.MetodoPago;
import com.samuelcuero.saborespacifico.model.enums.RolUsuario;
import com.samuelcuero.saborespacifico.model.enums.TipoPedido;
import com.samuelcuero.saborespacifico.repository.PagoRepository;
import com.samuelcuero.saborespacifico.repository.PedidoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class PagoService {

    private final PagoRepository pagoRepository;
    private final PedidoRepository pedidoRepository;
    private final PedidoService pedidoService;

    public PagoService(PagoRepository pagoRepository,
                       PedidoRepository pedidoRepository,
                       PedidoService pedidoService) {
        this.pagoRepository = pagoRepository;
        this.pedidoRepository = pedidoRepository;
        this.pedidoService = pedidoService;
    }

    @Transactional(readOnly = true)
    public List<Pago> listarTodos() {
        return pagoRepository.findAllByOrderByFechaPagoDesc();
    }

    @Transactional(readOnly = true)
    public Pago obtenerPorId(Long id) {
        return pagoRepository.findDetalleById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No se encontró el pago con ID " + id));
    }

    @Transactional(readOnly = true)
    public Pago obtenerPorPedidoId(Long pedidoId) {
        return pagoRepository.findByPedidoId(pedidoId)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe pago registrado para el pedido con ID " + pedidoId));
    }

    @Transactional
    public Pago registrarPago(PagoFormDTO dto, Usuario actor) {
        Pedido pedido = pedidoService.obtenerCompletoPorId(dto.getPedidoId());

        if (pagoRepository.existsByPedidoId(pedido.getId()) || pedido.getEstado() == EstadoPedido.PAGADO) {
            throw new ReglaNegocioException("El pedido " + pedido.getNumeroPedido() + " ya tiene un pago registrado y cuenta cerrada.");
        }

        if (pedido.getEstado() != EstadoPedido.ENTREGADO) {
            throw new ReglaNegocioException("Solo se puede registrar el pago y cierre de cuenta cuando el pedido ha sido ENTREGADO (estado actual: "
                    + pedido.getEstado().getEtiqueta() + ").");
        }

        if (actor.getRol() == RolUsuario.DOMICILIARIO) {
            if (pedido.getTipo() != TipoPedido.DOMICILIO
                    || pedido.getDomiciliario() == null
                    || !pedido.getDomiciliario().getId().equals(actor.getId())) {
                throw new ReglaNegocioException("El domiciliario solo puede recaudar pagos de domicilios asignados a su cuenta.");
            }
        } else if (actor.getRol() != RolUsuario.ADMIN && actor.getRol() != RolUsuario.MESERO) {
            throw new ReglaNegocioException("Su rol no tiene autorización para registrar cobros.");
        }

        // Recalcular total critico en servidor antes de liquidar
        pedidoService.recalcularTotalesEnServidor(pedido);
        BigDecimal totalServidor = pedido.getTotal();

        if (dto.getMontoRecibido() == null || dto.getMontoRecibido().compareTo(totalServidor) < 0) {
            throw new ReglaNegocioException("montoRecibido",
                    "El monto recibido ($" + dto.getMontoRecibido()
                            + ") es insuficiente para cubrir el total del pedido ($" + totalServidor + ").");
        }

        BigDecimal montoRecibidoFinal = dto.getMetodoPago() == MetodoPago.EFECTIVO
                ? dto.getMontoRecibido()
                : totalServidor;
        BigDecimal cambio = montoRecibidoFinal.subtract(totalServidor);

        Pago pago = new Pago();
        pago.setPedido(pedido);
        pago.setRegistradoPor(actor);
        pago.setMetodoPago(dto.getMetodoPago());
        pago.setMontoTotal(totalServidor);
        pago.setMontoRecibido(montoRecibidoFinal);
        pago.setCambio(cambio);
        pago.setReferenciaTransaccion(generarReferenciaTransaccion(dto.getMetodoPago()));
        pago.setObservaciones(dto.getObservaciones() != null && !dto.getObservaciones().isBlank()
                ? dto.getObservaciones().trim()
                : "Pago registrado satisfactoriamente");

        Pago pagoGuardado = pagoRepository.save(pago);

        EstadoPedido anterior = pedido.getEstado();
        pedido.setEstado(EstadoPedido.PAGADO);
        pedido.setFechaCierre(LocalDateTime.now());
        pedido.setPago(pagoGuardado);
        pedidoRepository.save(pedido);

        if (pedido.getMesa() != null) {
            pedidoService.liberarMesaSiNoTienePedidosActivos(pedido.getMesa());
        }

        pedidoService.registrarHistorial(pedido, anterior, EstadoPedido.PAGADO, actor,
                "Cuenta cerrada con " + dto.getMetodoPago().getEtiqueta() + " (Ref: " + pagoGuardado.getReferenciaTransaccion() + ")");

        return pagoGuardado;
    }

    private String generarReferenciaTransaccion(MetodoPago metodo) {
        String prefijo = switch (metodo) {
            case EFECTIVO -> "TRX-EFE";
            case TARJETA -> "TRX-TRJ";
            case TRANSFERENCIA -> "TRX-TRF";
        };
        String codigo = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        return prefijo + "-" + LocalDate.now().getYear() + "-" + codigo;
    }
}
