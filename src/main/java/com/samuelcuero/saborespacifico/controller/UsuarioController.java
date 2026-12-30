package com.samuelcuero.saborespacifico.controller;

import com.samuelcuero.saborespacifico.dto.UsuarioFormDTO;
import com.samuelcuero.saborespacifico.exception.ReglaNegocioException;
import com.samuelcuero.saborespacifico.mapper.ClienteUsuarioMapper;
import com.samuelcuero.saborespacifico.model.entity.Usuario;
import com.samuelcuero.saborespacifico.model.enums.RolUsuario;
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
@RequestMapping("/usuarios")
@PreAuthorize("hasRole('ADMIN')")
public class UsuarioController {

    private final UsuarioService usuarioService;
    private final ClienteUsuarioMapper mapper;

    public UsuarioController(UsuarioService usuarioService, ClienteUsuarioMapper mapper) {
        this.usuarioService = usuarioService;
        this.mapper = mapper;
    }

    @GetMapping
    public String listar(Model model) {
        model.addAttribute("usuarios", usuarioService.listarTodos());
        return "usuarios/lista";
    }

    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        model.addAttribute("usuarioForm", new UsuarioFormDTO());
        model.addAttribute("roles", RolUsuario.values());
        model.addAttribute("modoEdicion", false);
        return "usuarios/formulario";
    }

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Long id, Model model) {
        Usuario usuario = usuarioService.obtenerPorId(id);
        model.addAttribute("usuarioForm", mapper.toUsuarioForm(usuario));
        model.addAttribute("roles", RolUsuario.values());
        model.addAttribute("modoEdicion", true);
        return "usuarios/formulario";
    }

    @PostMapping("/guardar")
    public String guardar(@Valid @ModelAttribute("usuarioForm") UsuarioFormDTO form,
                          BindingResult bindingResult,
                          Model model,
                          RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("roles", RolUsuario.values());
            model.addAttribute("modoEdicion", form.getId() != null);
            return "usuarios/formulario";
        }
        try {
            usuarioService.guardar(form);
            redirectAttributes.addFlashAttribute("mensajeExito", "Usuario guardado exitosamente.");
            return "redirect:/usuarios";
        } catch (ReglaNegocioException ex) {
            if (ex.getCampo() != null) {
                bindingResult.rejectValue(ex.getCampo(), "regla.negocio", ex.getMessage());
            }
            model.addAttribute("errorNegocio", ex.getMessage());
            model.addAttribute("roles", RolUsuario.values());
            model.addAttribute("modoEdicion", form.getId() != null);
            return "usuarios/formulario";
        }
    }

    @PostMapping("/{id}/alternar-estado")
    public String alternarEstado(@PathVariable Long id,
                                 Authentication authentication,
                                 RedirectAttributes redirectAttributes) {
        try {
            Usuario u = usuarioService.alternarEstado(id, authentication.getName());
            redirectAttributes.addFlashAttribute("mensajeExito",
                    "Usuario '" + u.getUsername() + "' " + (u.isActivo() ? "activado." : "desactivado."));
        } catch (ReglaNegocioException ex) {
            redirectAttributes.addFlashAttribute("mensajeError", ex.getMessage());
        }
        return "redirect:/usuarios";
    }
}
