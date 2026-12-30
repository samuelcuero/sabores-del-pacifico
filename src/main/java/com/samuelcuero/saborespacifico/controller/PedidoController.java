package com.samuelcuero.saborespacifico.controller;

import com.samuelcuero.saborespacifico.dto.AgregarItemPedidoDTO;
import com.samuelcuero.saborespacifico.dto.PedidoFormDTO;
import com.samuelcuero.saborespacifico.exception.ReglaNegocioException;
import com.samuelcuero.saborespacifico.model.entity.Cliente;
import com.samuelcuero.saborespacifico.model.entity.Pedido;
import com.samuelcuero.saborespacifico.model.entity.Reserva;
import com.samuelcuero.saborespacifico.model.entity.Usuario;
import com.samuelcuero.saborespacifico.model.enums.EstadoPedido;
import com.samuelcuero.saborespacifico.model.enums.RolUsuario;
import com.samuelcuero.saborespacifico.model.enums.TipoPedido;
import com.samuelcuero.saborespacifico.service.*;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;

@Controller
@RequestMapping("/pedidos")
public class PedidoController {

    private final PedidoService pedidoService;
    private final PlatoService platoService;
    private final MesaService mesaService;
    private final ClienteService clienteService;
    private final ReservaService reservaService;
    private final UsuarioService usuarioService;

    public PedidoController(PedidoService pedidoService,
                            PlatoService platoService,
                            MesaService mesaService,
                            ClienteService clienteService,
                            ReservaService reservaService,
                            UsuarioService usuarioService) {
        this.pedidoService = pedidoService;
        this.platoService = platoService;
        this.mesaService = mesaService;
        this.clienteService = clienteService;
        this.reservaService = reservaService;
        this.usuarioService = usuarioService;
    }

    @GetMapping
    public String listar(@RequestParam(required = false) TipoPedido tipo,
                         @RequestParam(required = false) EstadoPedido estado,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
                         Authentication authentication,
                         Model model) {
        Usuario actor = usuarioService.obtenerPorUsername(authentication.getName());
        Long clienteFiltro = null;
        Long domiciliarioFiltro = null;

        if (actor.getRol() == RolUsuario.CLIENTE) {
            clienteFiltro = clienteService.buscarPorUsuarioId(actor.getId())
                    .map(Cliente::getId)
                    .orElse(-1L);
        } else if (actor.getRol() == RolUsuario.DOMICILIARIO) {
            domiciliarioFiltro = actor.getId();
            tipo = TipoPedido.DOMICILIO;
        }

        model.addAttribute("pedidos", pedidoService.buscarPedidos(tipo, estado, clienteFiltro, domiciliarioFiltro, desde, hasta));
        model.addAttribute("tiposPedido", TipoPedido.values());
        model.addAttribute("estadosPedido", EstadoPedido.values());
        model.addAttribute("tipo", tipo);
        model.addAttribute("estado", estado);
        model.addAttribute("desde", desde);
        model.addAttribute("hasta", hasta);
        return "pedidos/lista";
    }

    @GetMapping("/nuevo")
    @PreAuthorize("hasAnyRole('ADMIN', 'MESERO', 'CLIENTE')")
    public String nuevo(@RequestParam(required = false) TipoPedido tipo,
                        @RequestParam(required = false) Long reservaId,
                        @RequestParam(required = false) Long mesaId,
                        Authentication authentication,
                        Model model) {
        Usuario actor = usuarioService.obtenerPorUsername(authentication.getName());
        PedidoFormDTO form = new PedidoFormDTO();

        if (actor.getRol() == RolUsuario.CLIENTE) {
            form.setTipo(TipoPedido.DOMICILIO);
            clienteService.buscarPorUsuarioId(actor.getId()).ifPresent(c -> {
                form.setClienteId(c.getId());
                form.setDireccionEntrega(c.getDireccion());
                form.setTelefonoContacto(c.getTelefono());
            });
        } else {
            if (tipo != null) {
                form.setTipo(tipo);
            }
            if (mesaId != null) {
                form.setTipo(TipoPedido.MESA);
                form.setMesaId(mesaId);
            }
            if (reservaId != null) {
                Reserva r = reservaService.obtenerPorId(reservaId);
                form.setTipo(TipoPedido.MESA);
                form.setReservaId(r.getId());
                form.setMesaId(r.getMesa().getId());
                form.setClienteId(r.getCliente().getId());
                form.setObservaciones("Atención de reserva " + r.getCodigoReserva());
            }
        }

        form.asegurarFilasMinimas(3);
        cargarCatalogosFormulario(model, actor);
        model.addAttribute("pedidoForm", form);
        return "pedidos/formulario";
    }

    @PostMapping("/guardar")
    @PreAuthorize("hasAnyRole('ADMIN', 'MESERO', 'CLIENTE')")
    public String guardar(@Valid @ModelAttribute("pedidoForm") PedidoFormDTO form,
                          BindingResult bindingResult,
                          Authentication authentication,
                          Model model,
                          RedirectAttributes redirectAttributes) {
        Usuario actor = usuarioService.obtenerPorUsername(authentication.getName());
        if (bindingResult.hasErrors()) {
            form.asegurarFilasMinimas(3);
            cargarCatalogosFormulario(model, actor);
            return "pedidos/formulario";
        }
        try {
            Pedido creado = pedidoService.crearPedido(form, actor);
            redirectAttributes.addFlashAttribute("mensajeExito",
                    "Pedido " + creado.getNumeroPedido() + " registrado exitosamente por un total de $" + creado.getTotal() + ".");
            return "redirect:/pedidos/" + creado.getId();
        } catch (ReglaNegocioException ex) {
            if (ex.getCampo() != null) {
                bindingResult.rejectValue(ex.getCampo(), "regla.negocio", ex.getMessage());
            }
            form.asegurarFilasMinimas(3);
            model.addAttribute("errorNegocio", ex.getMessage());
            cargarCatalogosFormulario(model, actor);
            return "pedidos/formulario";
        }
    }

    @GetMapping("/{id}")
    public String detalle(@PathVariable Long id,
                          Authentication authentication,
                          Model model) {
        Usuario actor = usuarioService.obtenerPorUsername(authentication.getName());
        Pedido pedido = pedidoService.obtenerCompletoPorId(id);
        verificarAccesoLecturaPedido(pedido, actor);

        model.addAttribute("pedido", pedido);
        model.addAttribute("historial", pedidoService.obtenerHistorial(id));
        model.addAttribute("agregarItemForm", new AgregarItemPedidoDTO());
        model.addAttribute("platosDisponibles", platoService.listarDisponiblesConStock());
        model.addAttribute("domiciliarios", usuarioService.listarActivosPorRol(RolUsuario.DOMICILIARIO));
        return "pedidos/detalle";
    }

    @PostMapping("/{id}/agregar-item")
    @PreAuthorize("hasAnyRole('ADMIN', 'MESERO')")
    public String agregarItem(@PathVariable Long id,
                              @Valid @ModelAttribute("agregarItemForm") AgregarItemPedidoDTO form,
                              BindingResult bindingResult,
                              Authentication authentication,
                              Model model,
                              RedirectAttributes redirectAttributes) {
        Usuario actor = usuarioService.obtenerPorUsername(authentication.getName());
        if (bindingResult.hasErrors()) {
            Pedido pedido = pedidoService.obtenerCompletoPorId(id);
            model.addAttribute("pedido", pedido);
            model.addAttribute("historial", pedidoService.obtenerHistorial(id));
            model.addAttribute("platosDisponibles", platoService.listarDisponiblesConStock());
            model.addAttribute("domiciliarios", usuarioService.listarActivosPorRol(RolUsuario.DOMICILIARIO));
            return "pedidos/detalle";
        }
        try {
            Pedido actualizado = pedidoService.agregarItem(id, form, actor);
            redirectAttributes.addFlashAttribute("mensajeExito",
                    "Plato adicionado. Nuevo total calculado: $" + actualizado.getTotal() + ".");
        } catch (ReglaNegocioException ex) {
            redirectAttributes.addFlashAttribute("mensajeError", ex.getMessage());
        }
        return "redirect:/pedidos/" + id;
    }

    @PostMapping("/{id}/cambiar-estado")
    public String cambiarEstado(@PathVariable Long id,
                                @RequestParam EstadoPedido nuevoEstado,
                                @RequestParam(required = false) String comentario,
                                @RequestParam(required = false, defaultValue = "detalle") String origen,
                                Authentication authentication,
                                RedirectAttributes redirectAttributes) {
        Usuario actor = usuarioService.obtenerPorUsername(authentication.getName());
        try {
            Pedido actualizado = pedidoService.cambiarEstado(id, nuevoEstado, comentario, actor);
            redirectAttributes.addFlashAttribute("mensajeExito",
                    "Pedido " + actualizado.getNumeroPedido() + " actualizado a estado: " + actualizado.getEstado().getEtiqueta() + ".");
        } catch (ReglaNegocioException ex) {
            redirectAttributes.addFlashAttribute("mensajeError", ex.getMessage());
        }

        if ("cocina".equalsIgnoreCase(origen)) {
            return "redirect:/cocina";
        }
        if ("domicilios".equalsIgnoreCase(origen)) {
            return "redirect:/domicilios";
        }
        return "redirect:/pedidos/" + id;
    }

    private void verificarAccesoLecturaPedido(Pedido pedido, Usuario actor) {
        if (actor.getRol() == RolUsuario.CLIENTE) {
            Cliente clienteActor = clienteService.buscarPorUsuarioId(actor.getId())
                    .orElseThrow(() -> new AccessDeniedException("Sin perfil de cliente"));
            if (pedido.getCliente() == null || !pedido.getCliente().getId().equals(clienteActor.getId())) {
                throw new AccessDeniedException("No puede consultar pedidos de otro cliente.");
            }
        } else if (actor.getRol() == RolUsuario.DOMICILIARIO) {
            if (pedido.getTipo() != TipoPedido.DOMICILIO
                    || pedido.getDomiciliario() == null
                    || !pedido.getDomiciliario().getId().equals(actor.getId())) {
                throw new AccessDeniedException("Solo puede ver domicilios asignados a su cuenta.");
            }
        }
    }

    private void cargarCatalogosFormulario(Model model, Usuario actor) {
        model.addAttribute("platosDisponibles", platoService.listarDisponiblesConStock());
        model.addAttribute("costoDomicilioBase", pedidoService.getCostoDomicilioBase());
        if (actor.getRol() != RolUsuario.CLIENTE) {
            model.addAttribute("mesasDisponibles", mesaService.listarDisponiblesParaPedido());
            model.addAttribute("clientes", clienteService.listarActivos());
            model.addAttribute("domiciliarios", usuarioService.listarActivosPorRol(RolUsuario.DOMICILIARIO));
        }
    }
}
