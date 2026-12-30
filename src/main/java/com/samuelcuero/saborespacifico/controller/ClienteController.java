package com.samuelcuero.saborespacifico.controller;

import com.samuelcuero.saborespacifico.dto.ClienteFormDTO;
import com.samuelcuero.saborespacifico.exception.ReglaNegocioException;
import com.samuelcuero.saborespacifico.mapper.ClienteUsuarioMapper;
import com.samuelcuero.saborespacifico.model.entity.Cliente;
import com.samuelcuero.saborespacifico.model.entity.Usuario;
import com.samuelcuero.saborespacifico.service.ClienteService;
import com.samuelcuero.saborespacifico.service.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class ClienteController {

    private final ClienteService clienteService;
    private final UsuarioService usuarioService;
    private final ClienteUsuarioMapper mapper;

    public ClienteController(ClienteService clienteService,
                             UsuarioService usuarioService,
                             ClienteUsuarioMapper mapper) {
        this.clienteService = clienteService;
        this.usuarioService = usuarioService;
        this.mapper = mapper;
    }

    @GetMapping("/clientes")
    @PreAuthorize("hasAnyRole('ADMIN', 'MESERO', 'DOMICILIARIO')")
    public String listar(@RequestParam(required = false) String filtro, Model model) {
        model.addAttribute("clientes", clienteService.buscarPorFiltro(filtro));
        model.addAttribute("filtro", filtro);
        return "clientes/lista";
    }

    @GetMapping("/clientes/nuevo")
    @PreAuthorize("hasAnyRole('ADMIN', 'MESERO')")
    public String nuevo(Model model) {
        model.addAttribute("clienteForm", new ClienteFormDTO());
        model.addAttribute("modoEdicion", false);
        return "clientes/formulario";
    }

    @GetMapping("/clientes/{id}/editar")
    @PreAuthorize("hasAnyRole('ADMIN', 'MESERO')")
    public String editar(@PathVariable Long id, Model model) {
        Cliente cliente = clienteService.obtenerPorId(id);
        model.addAttribute("clienteForm", mapper.toClienteForm(cliente));
        model.addAttribute("modoEdicion", true);
        return "clientes/formulario";
    }

    @PostMapping("/clientes/guardar")
    @PreAuthorize("hasAnyRole('ADMIN', 'MESERO')")
    public String guardar(@Valid @ModelAttribute("clienteForm") ClienteFormDTO form,
                          BindingResult bindingResult,
                          Model model,
                          RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("modoEdicion", form.getId() != null);
            return "clientes/formulario";
        }
        try {
            clienteService.guardar(form);
            redirectAttributes.addFlashAttribute("mensajeExito", "Datos del cliente guardados correctamente.");
            return "redirect:/clientes";
        } catch (ReglaNegocioException ex) {
            if (ex.getCampo() != null) {
                bindingResult.rejectValue(ex.getCampo(), "regla.negocio", ex.getMessage());
            }
            model.addAttribute("errorNegocio", ex.getMessage());
            model.addAttribute("modoEdicion", form.getId() != null);
            return "clientes/formulario";
        }
    }

    @PostMapping("/clientes/{id}/alternar-estado")
    @PreAuthorize("hasRole('ADMIN')")
    public String alternarEstado(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        Cliente cliente = clienteService.alternarEstado(id);
        redirectAttributes.addFlashAttribute("mensajeExito",
                "Cliente '" + cliente.getNombreCompleto() + "' " + (cliente.isActivo() ? "activado." : "desactivado."));
        return "redirect:/clientes";
    }

    @GetMapping("/mi-perfil")
    @PreAuthorize("hasRole('CLIENTE')")
    public String verMiPerfil(Authentication authentication, Model model) {
        Usuario actor = usuarioService.obtenerPorUsername(authentication.getName());
        Cliente cliente = clienteService.buscarPorUsuarioId(actor.getId())
                .orElseThrow(() -> new ReglaNegocioException("Su usuario no tiene ficha de cliente asociada."));
        model.addAttribute("clienteForm", mapper.toClienteForm(cliente));
        return "clientes/perfil";
    }

    @PostMapping("/mi-perfil")
    @PreAuthorize("hasRole('CLIENTE')")
    public String actualizarMiPerfil(@Valid @ModelAttribute("clienteForm") ClienteFormDTO form,
                                     BindingResult bindingResult,
                                     Authentication authentication,
                                     Model model,
                                     RedirectAttributes redirectAttributes) {
        Usuario actor = usuarioService.obtenerPorUsername(authentication.getName());
        Cliente clienteActual = clienteService.buscarPorUsuarioId(actor.getId())
                .orElseThrow(() -> new ReglaNegocioException("Su usuario no tiene ficha de cliente asociada."));
        form.setId(clienteActual.getId());
        form.setActivo(true);

        if (bindingResult.hasErrors()) {
            return "clientes/perfil";
        }
        try {
            clienteService.guardar(form);
            redirectAttributes.addFlashAttribute("mensajeExito", "Su perfil de cliente fue actualizado correctamente.");
            return "redirect:/mi-perfil";
        } catch (ReglaNegocioException ex) {
            if (ex.getCampo() != null) {
                bindingResult.rejectValue(ex.getCampo(), "regla.negocio", ex.getMessage());
            }
            model.addAttribute("errorNegocio", ex.getMessage());
            return "clientes/perfil";
        }
    }
}
