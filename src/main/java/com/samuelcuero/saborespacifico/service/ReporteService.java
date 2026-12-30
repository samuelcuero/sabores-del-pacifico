package com.samuelcuero.saborespacifico.service;

import com.samuelcuero.saborespacifico.dto.PlatoMasVendidoDTO;
import com.samuelcuero.saborespacifico.dto.ResumenDashboardDTO;
import com.samuelcuero.saborespacifico.dto.VentaDiariaDTO;
import com.samuelcuero.saborespacifico.model.entity.Pago;
import com.samuelcuero.saborespacifico.model.entity.Pedido;
import com.samuelcuero.saborespacifico.model.enums.*;
import com.samuelcuero.saborespacifico.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;

@Service
public class ReporteService {

    private final PedidoRepository pedidoRepository;
    private final DetallePedidoRepository detallePedidoRepository;
    private final PagoRepository pagoRepository;
    private final MesaRepository mesaRepository;
    private final ReservaRepository reservaRepository;
    private final PlatoRepository platoRepository;

    public ReporteService(PedidoRepository pedidoRepository,
                          DetallePedidoRepository detallePedidoRepository,
                          PagoRepository pagoRepository,
                          MesaRepository mesaRepository,
                          ReservaRepository reservaRepository,
                          PlatoRepository platoRepository) {
        this.pedidoRepository = pedidoRepository;
        this.detallePedidoRepository = detallePedidoRepository;
        this.pagoRepository = pagoRepository;
        this.mesaRepository = mesaRepository;
        this.reservaRepository = reservaRepository;
        this.platoRepository = platoRepository;
    }

    @Transactional(readOnly = true)
    public ResumenDashboardDTO obtenerResumenDashboard() {
        ResumenDashboardDTO dto = new ResumenDashboardDTO();
        dto.setMesasDisponibles(mesaRepository.countByActivaTrueAndEstado(EstadoMesa.DISPONIBLE));
        dto.setMesasOcupadas(mesaRepository.countByActivaTrueAndEstado(EstadoMesa.OCUPADA));
        dto.setReservasHoy(reservaRepository.countByFechaReservaAndEstadoIn(
                LocalDate.now(), List.of(EstadoReserva.PENDIENTE, EstadoReserva.CONFIRMADA)
        ));
        dto.setPedidosActivos(pedidoRepository.countByEstadoIn(
                List.of(EstadoPedido.RECIBIDO, EstadoPedido.EN_PREPARACION, EstadoPedido.LISTO, EstadoPedido.ENTREGADO)
        ));
        dto.setPedidosEnCocina(pedidoRepository.countByEstadoIn(
                List.of(EstadoPedido.RECIBIDO, EstadoPedido.EN_PREPARACION)
        ));
        dto.setDomiciliosPendientes(pedidoRepository.countByTipoAndEstadoIn(
                TipoPedido.DOMICILIO,
                List.of(EstadoPedido.RECIBIDO, EstadoPedido.EN_PREPARACION, EstadoPedido.LISTO, EstadoPedido.ENTREGADO)
        ));
        dto.setPlatosStockBajo(platoRepository.contarConStockBajo());

        LocalDate hoy = LocalDate.now();
        List<Pedido> pagadosHoy = pedidoRepository.buscarPagadosEnRango(hoy.atStartOfDay(), hoy.atTime(LocalTime.MAX));
        BigDecimal totalHoy = pagadosHoy.stream()
                .map(Pedido::getTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        dto.setVentasHoy(totalHoy);
        return dto;
    }

    @Transactional(readOnly = true)
    public List<VentaDiariaDTO> obtenerVentasDiarias(LocalDate fechaInicio, LocalDate fechaFin) {
        LocalDateTime desde = fechaInicio.atStartOfDay();
        LocalDateTime hasta = fechaFin.atTime(LocalTime.MAX);
        List<Pedido> pedidosPagados = pedidoRepository.buscarPagadosEnRango(desde, hasta);

        Map<LocalDate, AcumuladorDia> mapa = new TreeMap<>(Comparator.reverseOrder());
        for (Pedido p : pedidosPagados) {
            LocalDate dia = p.getFechaCierre() != null
                    ? p.getFechaCierre().toLocalDate()
                    : p.getFechaCreacion().toLocalDate();
            AcumuladorDia acc = mapa.computeIfAbsent(dia, k -> new AcumuladorDia());
            acc.cantidadPedidos++;
            acc.totalRecaudado = acc.totalRecaudado.add(p.getTotal());
            if (p.getTipo() == TipoPedido.MESA) {
                acc.pedidosMesa++;
                acc.totalMesa = acc.totalMesa.add(p.getTotal());
            } else {
                acc.pedidosDomicilio++;
                acc.totalDomicilio = acc.totalDomicilio.add(p.getTotal());
            }
        }

        List<VentaDiariaDTO> resultado = new ArrayList<>();
        for (Map.Entry<LocalDate, AcumuladorDia> entry : mapa.entrySet()) {
            AcumuladorDia a = entry.getValue();
            resultado.add(new VentaDiariaDTO(
                    entry.getKey(),
                    a.cantidadPedidos,
                    a.pedidosMesa,
                    a.pedidosDomicilio,
                    a.totalMesa,
                    a.totalDomicilio,
                    a.totalRecaudado
            ));
        }
        return resultado;
    }

    @Transactional(readOnly = true)
    public Map<MetodoPago, BigDecimal> obtenerRecaudoPorMetodoPago(LocalDate fechaInicio, LocalDate fechaFin) {
        Map<MetodoPago, BigDecimal> resumen = new EnumMap<>(MetodoPago.class);
        for (MetodoPago m : MetodoPago.values()) {
            resumen.put(m, BigDecimal.ZERO);
        }
        List<Pago> pagos = pagoRepository.findByFechaPagoBetweenOrderByFechaPagoDesc(
                fechaInicio.atStartOfDay(),
                fechaFin.atTime(LocalTime.MAX)
        );
        for (Pago pago : pagos) {
            resumen.merge(pago.getMetodoPago(), pago.getMontoTotal(), BigDecimal::add);
        }
        return resumen;
    }

    @Transactional(readOnly = true)
    public List<PlatoMasVendidoDTO> obtenerPlatosMasVendidos(LocalDate fechaInicio, LocalDate fechaFin) {
        return detallePedidoRepository.obtenerPlatosMasVendidos(
                List.of(EstadoPedido.ENTREGADO, EstadoPedido.PAGADO),
                fechaInicio.atStartOfDay(),
                fechaFin.atTime(LocalTime.MAX)
        );
    }

    private static class AcumuladorDia {
        long cantidadPedidos = 0;
        long pedidosMesa = 0;
        long pedidosDomicilio = 0;
        BigDecimal totalMesa = BigDecimal.ZERO;
        BigDecimal totalDomicilio = BigDecimal.ZERO;
        BigDecimal totalRecaudado = BigDecimal.ZERO;
    }
}
