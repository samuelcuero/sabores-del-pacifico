package com.samuelcuero.saborespacifico.service;

import com.samuelcuero.saborespacifico.dto.AgregarItemPedidoDTO;
import com.samuelcuero.saborespacifico.dto.ItemPedidoFormDTO;
import com.samuelcuero.saborespacifico.dto.PedidoFormDTO;
import com.samuelcuero.saborespacifico.exception.RecursoNoEncontradoException;
import com.samuelcuero.saborespacifico.exception.ReglaNegocioException;
import com.samuelcuero.saborespacifico.model.entity.*;
import com.samuelcuero.saborespacifico.model.enums.*;
import com.samuelcuero.saborespacifico.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;

@Service
public class PedidoService {

    private static final Set<EstadoPedido> ESTADOS_ACTIVOS = EnumSet.of(
            EstadoPedido.RECIBIDO,
            EstadoPedido.EN_PREPARACION,
            EstadoPedido.LISTO,
            EstadoPedido.ENTREGADO
    );

    private final PedidoRepository pedidoRepository;
    private final PlatoRepository platoRepository;
    private final MesaRepository mesaRepository;
    private final ClienteRepository clienteRepository;
    private final ReservaRepository reservaRepository;
    private final UsuarioRepository usuarioRepository;
    private final HistorialEstadoPedidoRepository historialRepository;
    private final BigDecimal costoDomicilioBase;

    public PedidoService(PedidoRepository pedidoRepository,
                         PlatoRepository platoRepository,
                         MesaRepository mesaRepository,
                         ClienteRepository clienteRepository,
                         ReservaRepository reservaRepository,
                         UsuarioRepository usuarioRepository,
                         HistorialEstadoPedidoRepository historialRepository,
                         @Value("${app.restaurante.costo-domicilio:5000.00}") BigDecimal costoDomicilioBase) {
        this.pedidoRepository = pedidoRepository;
        this.platoRepository = platoRepository;
        this.mesaRepository = mesaRepository;
        this.clienteRepository = clienteRepository;
        this.reservaRepository = reservaRepository;
        this.usuarioRepository = usuarioRepository;
        this.historialRepository = historialRepository;
        this.costoDomicilioBase = costoDomicilioBase;
    }

    public BigDecimal getCostoDomicilioBase() {
        return costoDomicilioBase;
    }

    @Transactional(readOnly = true)
    public Pedido obtenerCompletoPorId(Long id) {
        return pedidoRepository.findCompletoById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No se encontró el pedido con ID " + id));
    }

    @Transactional(readOnly = true)
    public List<HistorialEstadoPedido> obtenerHistorial(Long pedidoId) {
        return historialRepository.findByPedidoIdOrderByFechaCambioAsc(pedidoId);
    }

    @Transactional(readOnly = true)
    public List<Pedido> buscarPedidos(TipoPedido tipo,
                                      EstadoPedido estado,
                                      Long clienteId,
                                      Long domiciliarioId,
                                      LocalDate fechaDesde,
                                      LocalDate fechaHasta) {
        LocalDateTime desde = fechaDesde != null ? fechaDesde.atStartOfDay() : null;
        LocalDateTime hasta = fechaHasta != null ? fechaHasta.atTime(LocalTime.MAX) : null;
        return pedidoRepository.buscarPorFiltros(tipo, estado, clienteId, domiciliarioId, desde, hasta);
    }

    @Transactional(readOnly = true)
    public List<Pedido> listarTableroCocina() {
        return pedidoRepository.buscarParaCocina(
                List.of(EstadoPedido.RECIBIDO, EstadoPedido.EN_PREPARACION, EstadoPedido.LISTO)
        );
    }

    @Transactional(readOnly = true)
    public List<Pedido> listarDomicilios(Long domiciliarioId, EstadoPedido estado) {
        return pedidoRepository.buscarDomicilios(domiciliarioId, estado);
    }

    @Transactional
    public Pedido crearPedido(PedidoFormDTO dto, Usuario actor) {
        List<ItemPedidoFormDTO> itemsSeleccionados = new ArrayList<>();
        if (dto.getItems() != null) {
            for (ItemPedidoFormDTO item : dto.getItems()) {
                if (item != null && item.getPlatoId() != null) {
                    if (item.getCantidad() == null || item.getCantidad() < 1) {
                        throw new ReglaNegocioException("La cantidad de cada plato seleccionado debe ser mayor o igual a 1.");
                    }
                    itemsSeleccionados.add(item);
                }
            }
        }

        if (itemsSeleccionados.isEmpty()) {
            throw new ReglaNegocioException("Debe seleccionar al menos un plato válido para registrar el pedido.");
        }

        TipoPedido tipo = dto.getTipo();
        if (actor.getRol() == RolUsuario.CLIENTE) {
            tipo = TipoPedido.DOMICILIO;
        }

        Pedido pedido = new Pedido();
        pedido.setNumeroPedido(generarNumeroPedido());
        pedido.setTipo(tipo);
        pedido.setEstado(EstadoPedido.RECIBIDO);
        pedido.setObservaciones(dto.getObservaciones() != null ? dto.getObservaciones().trim() : null);

        if (tipo == TipoPedido.MESA) {
            configurarPedidoEnMesa(pedido, dto, actor);
        } else {
            configurarPedidoDomicilio(pedido, dto, actor);
        }

        // Validar disponibilidad y stock consolidado por plato antes de descontar
        Map<Long, Integer> cantidadesAcumuladas = new LinkedHashMap<>();
        for (ItemPedidoFormDTO item : itemsSeleccionados) {
            cantidadesAcumuladas.merge(item.getPlatoId(), item.getCantidad(), Integer::sum);
        }

        Map<Long, Plato> platosCargados = new HashMap<>();
        for (Map.Entry<Long, Integer> entry : cantidadesAcumuladas.entrySet()) {
            Plato plato = platoRepository.findWithCategoriaById(entry.getKey())
                    .orElseThrow(() -> new ReglaNegocioException("Uno de los platos seleccionados no existe."));
            if (!plato.isDisponible() || !plato.getCategoria().isActiva()) {
                throw new ReglaNegocioException("El plato '" + plato.getNombre() + "' no se encuentra disponible actualmente.");
            }
            if (plato.getStock() < entry.getValue()) {
                throw new ReglaNegocioException("Stock insuficiente para '" + plato.getNombre()
                        + "': disponibles " + plato.getStock() + ", solicitados " + entry.getValue() + ".");
            }
            platosCargados.put(plato.getId(), plato);
        }

        for (ItemPedidoFormDTO item : itemsSeleccionados) {
            Plato plato = platosCargados.get(item.getPlatoId());
            plato.setStock(plato.getStock() - item.getCantidad());
            platoRepository.save(plato);

            DetallePedido detalle = new DetallePedido();
            detalle.setPlato(plato);
            detalle.setCantidad(item.getCantidad());
            detalle.setPrecioUnitario(plato.getPrecio());
            detalle.setSubtotal(plato.getPrecio().multiply(BigDecimal.valueOf(item.getCantidad())));
            detalle.setNotas(item.getNotas() != null && !item.getNotas().isBlank() ? item.getNotas().trim() : null);
            pedido.agregarDetalle(detalle);
        }

        recalcularTotalesEnServidor(pedido);
        Pedido guardado = pedidoRepository.save(pedido);

        registrarHistorial(guardado, null, EstadoPedido.RECIBIDO, actor,
                tipo == TipoPedido.MESA
                        ? "Pedido creado en mesa " + guardado.getMesa().getCodigo()
                        : "Pedido a domicilio registrado");

        return guardado;
    }

    private void configurarPedidoEnMesa(Pedido pedido, PedidoFormDTO dto, Usuario actor) {
        if (actor.getRol() != RolUsuario.ADMIN && actor.getRol() != RolUsuario.MESERO) {
            throw new ReglaNegocioException("Solo personal de salón o administración puede abrir pedidos en mesa.");
        }

        Reserva reserva = null;
        if (dto.getReservaId() != null) {
            reserva = reservaRepository.findDetalleById(dto.getReservaId())
                    .orElseThrow(() -> new ReglaNegocioException("La reserva indicada no existe."));
            if (reserva.getEstado() != EstadoReserva.PENDIENTE && reserva.getEstado() != EstadoReserva.CONFIRMADA) {
                throw new ReglaNegocioException("La reserva " + reserva.getCodigoReserva() + " no se encuentra activa para abrir pedido.");
            }
            pedido.setReserva(reserva);
            if (dto.getMesaId() == null) {
                dto.setMesaId(reserva.getMesa().getId());
            }
            if (dto.getClienteId() == null) {
                dto.setClienteId(reserva.getCliente().getId());
            }
        }

        if (dto.getMesaId() == null) {
            throw new ReglaNegocioException("mesaId", "Debe seleccionar la mesa para un pedido en salón.");
        }

        Mesa mesa = mesaRepository.findById(dto.getMesaId())
                .orElseThrow(() -> new ReglaNegocioException("mesaId", "La mesa seleccionada no existe."));

        if (!mesa.isActiva() || mesa.getEstado() == EstadoMesa.MANTENIMIENTO) {
            throw new ReglaNegocioException("mesaId", "La mesa " + mesa.getCodigo() + " no está habilitada para atención.");
        }

        if (pedidoRepository.existsByMesaIdAndEstadoIn(mesa.getId(), ESTADOS_ACTIVOS)) {
            throw new ReglaNegocioException("mesaId",
                    "La mesa " + mesa.getCodigo() + " ya tiene una cuenta activa abierta.");
        }

        if (dto.getClienteId() != null) {
            Cliente cliente = clienteRepository.findById(dto.getClienteId())
                    .orElseThrow(() -> new ReglaNegocioException("clienteId", "El cliente seleccionado no existe."));
            pedido.setCliente(cliente);
        }

        if (reserva != null) {
            reserva.setEstado(EstadoReserva.CUMPLIDA);
            reservaRepository.save(reserva);
        }

        mesa.setEstado(EstadoMesa.OCUPADA);
        mesaRepository.save(mesa);

        pedido.setMesa(mesa);
        pedido.setMesero(actor);
        pedido.setCostoDomicilio(BigDecimal.ZERO);
    }

    private void configurarPedidoDomicilio(Pedido pedido, PedidoFormDTO dto, Usuario actor) {
        Cliente cliente;
        if (actor.getRol() == RolUsuario.CLIENTE) {
            cliente = clienteRepository.findByUsuarioId(actor.getId())
                    .orElseThrow(() -> new ReglaNegocioException("Su cuenta no tiene perfil de cliente vinculado."));
        } else {
            if (dto.getClienteId() == null) {
                throw new ReglaNegocioException("clienteId", "Debe seleccionar el cliente para un pedido a domicilio.");
            }
            cliente = clienteRepository.findById(dto.getClienteId())
                    .orElseThrow(() -> new ReglaNegocioException("clienteId", "El cliente seleccionado no existe."));
            pedido.setMesero(actor);
        }

        if (!cliente.isActivo()) {
            throw new ReglaNegocioException("El cliente seleccionado se encuentra inactivo.");
        }

        String direccion = (dto.getDireccionEntrega() != null && !dto.getDireccionEntrega().isBlank())
                ? dto.getDireccionEntrega().trim()
                : (cliente.getDireccion() != null ? cliente.getDireccion().trim() : "");

        if (direccion.isBlank()) {
            throw new ReglaNegocioException("direccionEntrega", "La dirección de entrega es obligatoria para pedidos a domicilio.");
        }

        String telefono = (dto.getTelefonoContacto() != null && !dto.getTelefonoContacto().isBlank())
                ? dto.getTelefonoContacto().trim()
                : (cliente.getTelefono() != null ? cliente.getTelefono().trim() : "");

        if (telefono.isBlank()) {
            throw new ReglaNegocioException("telefonoContacto", "El teléfono de contacto es obligatorio para pedidos a domicilio.");
        }

        if (dto.getDomiciliarioId() != null && actor.getRol() != RolUsuario.CLIENTE) {
            Usuario domiciliario = validarDomiciliario(dto.getDomiciliarioId());
            pedido.setDomiciliario(domiciliario);
        }

        pedido.setCliente(cliente);
        pedido.setDireccionEntrega(direccion);
        pedido.setTelefonoContacto(telefono);
        pedido.setCostoDomicilio(costoDomicilioBase);
    }

    @Transactional
    public Pedido agregarItem(Long pedidoId, AgregarItemPedidoDTO dto, Usuario actor) {
        Pedido pedido = obtenerCompletoPorId(pedidoId);
        if (pedido.getEstado() != EstadoPedido.RECIBIDO && pedido.getEstado() != EstadoPedido.EN_PREPARACION) {
            throw new ReglaNegocioException("Solo se pueden adicionar ítems a pedidos en estado RECIBIDO o EN PREPARACIÓN.");
        }

        Plato plato = platoRepository.findWithCategoriaById(dto.getPlatoId())
                .orElseThrow(() -> new ReglaNegocioException("platoId", "El plato seleccionado no existe."));

        if (!plato.isDisponible() || !plato.getCategoria().isActiva()) {
            throw new ReglaNegocioException("platoId", "El plato '" + plato.getNombre() + "' no está disponible.");
        }

        if (plato.getStock() < dto.getCantidad()) {
            throw new ReglaNegocioException("cantidad", "Stock insuficiente para '" + plato.getNombre()
                    + "': disponibles " + plato.getStock() + ".");
        }

        plato.setStock(plato.getStock() - dto.getCantidad());
        platoRepository.save(plato);

        DetallePedido detalle = new DetallePedido();
        detalle.setPlato(plato);
        detalle.setCantidad(dto.getCantidad());
        detalle.setPrecioUnitario(plato.getPrecio());
        detalle.setSubtotal(plato.getPrecio().multiply(BigDecimal.valueOf(dto.getCantidad())));
        detalle.setNotas(dto.getNotas() != null && !dto.getNotas().isBlank() ? dto.getNotas().trim() : null);
        pedido.agregarDetalle(detalle);

        recalcularTotalesEnServidor(pedido);
        Pedido guardado = pedidoRepository.save(pedido);

        registrarHistorial(guardado, guardado.getEstado(), guardado.getEstado(), actor,
                "Se adicionó " + dto.getCantidad() + "x " + plato.getNombre());

        return guardado;
    }

    @Transactional
    public Pedido cambiarEstado(Long pedidoId, EstadoPedido nuevoEstado, String comentario, Usuario actor) {
        if (nuevoEstado == EstadoPedido.PAGADO) {
            throw new ReglaNegocioException("El estado PAGADO solo puede establecerse registrando el pago correspondiente.");
        }

        Pedido pedido = obtenerCompletoPorId(pedidoId);
        EstadoPedido estadoActual = pedido.getEstado();

        if (!estadoActual.puedeTransicionarA(nuevoEstado)) {
            throw new ReglaNegocioException("Transición no permitida: un pedido en estado '"
                    + estadoActual.getEtiqueta() + "' no puede pasar a '" + nuevoEstado.getEtiqueta() + "'.");
        }

        validarPermisoTransicionPorRol(pedido, nuevoEstado, actor);

        if (nuevoEstado == EstadoPedido.CANCELADO) {
            String motivo = (comentario != null && !comentario.isBlank())
                    ? comentario.trim()
                    : "Cancelado por " + actor.getNombreCompleto();
            pedido.setMotivoCancelacion(motivo);
            pedido.setFechaCierre(LocalDateTime.now());

            // Devolver inventario al catalogo de platos
            for (DetallePedido detalle : pedido.getDetalles()) {
                Plato plato = detalle.getPlato();
                plato.setStock(plato.getStock() + detalle.getCantidad());
                platoRepository.save(plato);
            }
        }

        if (nuevoEstado == EstadoPedido.ENTREGADO
                && pedido.getTipo() == TipoPedido.DOMICILIO
                && pedido.getDomiciliario() == null) {
            throw new ReglaNegocioException("Debe asignar un domiciliario al pedido antes de marcarlo como ENTREGADO.");
        }

        pedido.setEstado(nuevoEstado);
        Pedido guardado = pedidoRepository.save(pedido);

        if (nuevoEstado == EstadoPedido.CANCELADO && guardado.getMesa() != null) {
            liberarMesaSiNoTienePedidosActivos(guardado.getMesa());
        }

        registrarHistorial(guardado, estadoActual, nuevoEstado, actor,
                comentario != null && !comentario.isBlank()
                        ? comentario.trim()
                        : "Cambio de estado a " + nuevoEstado.getEtiqueta());

        return guardado;
    }

    @Transactional
    public Pedido asignarDomiciliario(Long pedidoId, Long domiciliarioId, Usuario actor) {
        Pedido pedido = obtenerCompletoPorId(pedidoId);
        if (pedido.getTipo() != TipoPedido.DOMICILIO) {
            throw new ReglaNegocioException("Solo los pedidos de tipo DOMICILIO admiten asignación de repartidor.");
        }
        if (!pedido.getEstado().esActivo()) {
            throw new ReglaNegocioException("No se puede reasignar un pedido cerrado o cancelado.");
        }
        Usuario domiciliario = validarDomiciliario(domiciliarioId);
        pedido.setDomiciliario(domiciliario);
        Pedido guardado = pedidoRepository.save(pedido);

        registrarHistorial(guardado, guardado.getEstado(), guardado.getEstado(), actor,
                "Domiciliario asignado: " + domiciliario.getNombreCompleto());
        return guardado;
    }

    public void recalcularTotalesEnServidor(Pedido pedido) {
        BigDecimal subtotal = BigDecimal.ZERO;
        for (DetallePedido d : pedido.getDetalles()) {
            BigDecimal subLinea = d.getPrecioUnitario().multiply(BigDecimal.valueOf(d.getCantidad()));
            d.setSubtotal(subLinea);
            subtotal = subtotal.add(subLinea);
        }
        BigDecimal recargoDomicilio = pedido.getTipo() == TipoPedido.DOMICILIO
                ? (pedido.getCostoDomicilio() != null ? pedido.getCostoDomicilio() : costoDomicilioBase)
                : BigDecimal.ZERO;
        pedido.setCostoDomicilio(recargoDomicilio);
        pedido.setSubtotal(subtotal);
        pedido.setTotal(subtotal.add(recargoDomicilio));
    }

    public void liberarMesaSiNoTienePedidosActivos(Mesa mesa) {
        if (!pedidoRepository.existsByMesaIdAndEstadoIn(mesa.getId(), ESTADOS_ACTIVOS)) {
            mesa.setEstado(EstadoMesa.DISPONIBLE);
            mesaRepository.save(mesa);
        }
    }

    private void validarPermisoTransicionPorRol(Pedido pedido, EstadoPedido destino, Usuario actor) {
        RolUsuario rol = actor.getRol();
        if (rol == RolUsuario.ADMIN) {
            return;
        }
        if (rol == RolUsuario.COCINA) {
            if (destino != EstadoPedido.EN_PREPARACION && destino != EstadoPedido.LISTO) {
                throw new ReglaNegocioException("El rol Cocina solo está autorizado para pasar pedidos a EN PREPARACIÓN o LISTO.");
            }
            return;
        }
        if (rol == RolUsuario.DOMICILIARIO) {
            if (pedido.getTipo() != TipoPedido.DOMICILIO
                    || pedido.getDomiciliario() == null
                    || !pedido.getDomiciliario().getId().equals(actor.getId())
                    || destino != EstadoPedido.ENTREGADO) {
                throw new ReglaNegocioException("El domiciliario solo puede marcar como ENTREGADO los domicilios asignados a su cuenta.");
            }
            return;
        }
        if (rol == RolUsuario.MESERO) {
            if (destino == EstadoPedido.ENTREGADO) {
                return;
            }
            if (destino == EstadoPedido.CANCELADO && pedido.getEstado() == EstadoPedido.RECIBIDO) {
                return;
            }
            throw new ReglaNegocioException("El mesero solo puede entregar pedidos listos o cancelar pedidos recién recibidos.");
        }
        if (rol == RolUsuario.CLIENTE) {
            Cliente clienteActor = clienteRepository.findByUsuarioId(actor.getId())
                    .orElseThrow(() -> new ReglaNegocioException("Perfil de cliente no encontrado."));
            boolean esPropio = pedido.getCliente() != null && pedido.getCliente().getId().equals(clienteActor.getId());
            if (esPropio && destino == EstadoPedido.CANCELADO && pedido.getEstado() == EstadoPedido.RECIBIDO) {
                return;
            }
            throw new ReglaNegocioException("El cliente solo puede cancelar sus propios pedidos mientras estén en estado RECIBIDO.");
        }
    }

    private Usuario validarDomiciliario(Long domiciliarioId) {
        Usuario domiciliario = usuarioRepository.findById(domiciliarioId)
                .orElseThrow(() -> new ReglaNegocioException("domiciliarioId", "El domiciliario seleccionado no existe."));
        if (domiciliario.getRol() != RolUsuario.DOMICILIARIO || !domiciliario.isActivo()) {
            throw new ReglaNegocioException("domiciliarioId", "El usuario seleccionado no es un domiciliario activo.");
        }
        return domiciliario;
    }

    public void registrarHistorial(Pedido pedido,
                                   EstadoPedido anterior,
                                   EstadoPedido nuevo,
                                   Usuario actor,
                                   String comentario) {
        HistorialEstadoPedido h = new HistorialEstadoPedido();
        h.setPedido(pedido);
        h.setEstadoAnterior(anterior);
        h.setEstadoNuevo(nuevo);
        h.setUsuario(actor);
        h.setComentario(comentario);
        historialRepository.save(h);
    }

    private String generarNumeroPedido() {
        String sufijo = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        return "PED-" + LocalDate.now().getYear() + "-" + sufijo;
    }
}
