package com.samuelcuero.saborespacifico.controller;

import com.samuelcuero.saborespacifico.dto.ReservaFormDTO;
import com.samuelcuero.saborespacifico.exception.ReglaNegocioException;
import com.samuelcuero.saborespacifico.model.entity.Cliente;
import com.samuelcuero.saborespacifico.model.entity.Reserva;
import com.samuelcuero.saborespacifico.model.entity.Usuario;
import com.samuelcuero.saborespacifico.model.enums.EstadoReserva;
import com.samuelcuero.saborespacifico.model.enums.RolUsuario;
import com.samuelcuero.saborespacifico.service.ClienteService;
import com.samuelcuero.saborespacifico.service.MesaService;
import com.samuelcuero.saborespacifico.service.ReservaService;
import com.samuelcuero.saborespacifico.service.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.time.LocalTime;

@Controller
@RequestMapping("/reservas")
@PreAuthorize("hasAnyRole('ADMIN', 'MESERO', 'CLIENTE')")
public class ReservaController {

    private final ReservaService reservaService;
    private final ClienteService clienteService;
    private final MesaService mesaService;
    private final UsuarioService usuarioService;

    public ReservaController(ReservaService reservaService,
                             ClienteService clienteService,
                             MesaService mesaService,
                             UsuarioService usuarioService) {
        this.reservaService = reservaService;
        this.clienteService = clienteService;
        this.mesaService = mesaService;
        this.usuarioService = usuarioService;
    }

    @GetMapping
    public String listar(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
                         @RequestParam(required = false) EstadoReserva estado,
                         Authentication authentication,
                         Model model) {
        Usuario actor = usuarioService.obtenerPorUsername(authentication.getName());
        Long clienteFiltro = null;
        if (actor.getRol() == RolUsuario.CLIENTE) {
            clienteFiltro = clienteService.buscarPorUsuarioId(actor.getId())
                    .map(Cliente::getId)
                    .orElse(-1L);
        }
        model.addAttribute("reservas", reservaService.buscar(fecha, estado, clienteFiltro));
        model.addAttribute("estadosReserva", EstadoReserva.values());
        model.addAttribute("fecha", fecha);
        model.addAttribute("estado", estado);
        return "reservas/lista";
    }

    @GetMapping("/nueva")
    public String nueva(Authentication authentication, Model model) {
        Usuario actor = usuarioService.obtenerPorUsername(authentication.getName());
        ReservaFormDTO form = new ReservaFormDTO();
        form.setFechaReserva(LocalDate.now());
        form.setHoraReserva(LocalTime.of(19, 0));
        if (actor.getRol() == RolUsuario.CLIENTE) {
            clienteService.buscarPorUsuarioId(actor.getId())
                    .ifPresent(c -> form.setClienteId(c.getId()));
        }
        cargarCatalogosFormulario(model, actor);
        model.addAttribute("reservaForm", form);
        return "reservas/formulario";
    }

    @PostMapping("/guardar")
    public String guardar(@Valid @ModelAttribute("reservaForm") ReservaFormDTO form,
                          BindingResult bindingResult,
                          Authentication authentication,
                          Model model,
                          RedirectAttributes redirectAttributes) {
        Usuario actor = usuarioService.obtenerPorUsername(authentication.getName());
        if (bindingResult.hasErrors()) {
            cargarCatalogosFormulario(model, actor);
            return "reservas/formulario";
        }
        try {
            Reserva creada = reservaService.crearReserva(form, actor);
            redirectAttributes.addFlashAttribute("mensajeExito",
                    "Reserva " + creada.getCodigoReserva() + " registrada exitosamente para la mesa " + creada.getMesa().getCodigo() + ".");
            return "redirect:/reservas";
        } catch (ReglaNegocioException ex) {
            if (ex.getCampo() != null) {
                bindingResult.rejectValue(ex.getCampo(), "regla.negocio", ex.getMessage());
            }
            model.addAttribute("errorNegocio", ex.getMessage());
            cargarCatalogosFormulario(model, actor);
            return "reservas/formulario";
        }
    }

    @PostMapping("/{id}/confirmar")
    @PreAuthorize("hasAnyRole('ADMIN', 'MESERO')")
    public String confirmar(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            Reserva r = reservaService.confirmarReserva(id);
            redirectAttributes.addFlashAttribute("mensajeExito",
                    "Reserva " + r.getCodigoReserva() + " confirmada.");
        } catch (ReglaNegocioException ex) {
            redirectAttributes.addFlashAttribute("mensajeError", ex.getMessage());
        }
        return "redirect:/reservas";
    }

    @PostMapping("/{id}/cancelar")
    public String cancelar(@PathVariable Long id,
                           Authentication authentication,
                           RedirectAttributes redirectAttributes) {
        Usuario actor = usuarioService.obtenerPorUsername(authentication.getName());
        try {
            Reserva r = reservaService.cancelarReserva(id, actor);
            redirectAttributes.addFlashAttribute("mensajeExito",
                    "Reserva " + r.getCodigoReserva() + " cancelada.");
        } catch (ReglaNegocioException ex) {
            redirectAttributes.addFlashAttribute("mensajeError", ex.getMessage());
        }
        return "redirect:/reservas";
    }

    private void cargarCatalogosFormulario(Model model, Usuario actor) {
        model.addAttribute("mesas", mesaService.listarDisponiblesParaReserva());
        if (actor.getRol() != RolUsuario.CLIENTE) {
            model.addAttribute("clientes", clienteService.listarActivos());
        }
    }
}
