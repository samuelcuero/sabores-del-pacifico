package com.samuelcuero.saborespacifico.controller;

import com.samuelcuero.saborespacifico.dto.MesaFormDTO;
import com.samuelcuero.saborespacifico.exception.ReglaNegocioException;
import com.samuelcuero.saborespacifico.mapper.CatalogoMapper;
import com.samuelcuero.saborespacifico.model.entity.Mesa;
import com.samuelcuero.saborespacifico.model.enums.EstadoMesa;
import com.samuelcuero.saborespacifico.service.MesaService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/mesas")
public class MesaController {

    private final MesaService mesaService;
    private final CatalogoMapper mapper;

    public MesaController(MesaService mesaService, CatalogoMapper mapper) {
        this.mesaService = mesaService;
        this.mapper = mapper;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'MESERO')")
    public String listar(Model model) {
        model.addAttribute("mesas", mesaService.listarTodas());
        model.addAttribute("estadosMesa", EstadoMesa.values());
        return "mesas/lista";
    }

    @GetMapping("/nueva")
    @PreAuthorize("hasRole('ADMIN')")
    public String nueva(Model model) {
        model.addAttribute("mesaForm", new MesaFormDTO());
        model.addAttribute("estadosMesa", EstadoMesa.values());
        model.addAttribute("modoEdicion", false);
        return "mesas/formulario";
    }

    @GetMapping("/{id}/editar")
    @PreAuthorize("hasRole('ADMIN')")
    public String editar(@PathVariable Long id, Model model) {
        Mesa mesa = mesaService.obtenerPorId(id);
        model.addAttribute("mesaForm", mapper.toMesaForm(mesa));
        model.addAttribute("estadosMesa", EstadoMesa.values());
        model.addAttribute("modoEdicion", true);
        return "mesas/formulario";
    }

    @PostMapping("/guardar")
    @PreAuthorize("hasRole('ADMIN')")
    public String guardar(@Valid @ModelAttribute("mesaForm") MesaFormDTO form,
                          BindingResult bindingResult,
                          Model model,
                          RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("estadosMesa", EstadoMesa.values());
            model.addAttribute("modoEdicion", form.getId() != null);
            return "mesas/formulario";
        }
        try {
            mesaService.guardar(form);
            redirectAttributes.addFlashAttribute("mensajeExito", "Mesa guardada correctamente.");
            return "redirect:/mesas";
        } catch (ReglaNegocioException ex) {
            if (ex.getCampo() != null) {
                bindingResult.rejectValue(ex.getCampo(), "regla.negocio", ex.getMessage());
            }
            model.addAttribute("errorNegocio", ex.getMessage());
            model.addAttribute("estadosMesa", EstadoMesa.values());
            model.addAttribute("modoEdicion", form.getId() != null);
            return "mesas/formulario";
        }
    }

    @PostMapping("/{id}/cambiar-estado")
    @PreAuthorize("hasAnyRole('ADMIN', 'MESERO')")
    public String cambiarEstado(@PathVariable Long id,
                                @RequestParam EstadoMesa estado,
                                RedirectAttributes redirectAttributes) {
        try {
            Mesa actualizada = mesaService.cambiarEstadoOperativo(id, estado);
            redirectAttributes.addFlashAttribute("mensajeExito",
                    "Mesa " + actualizada.getCodigo() + " actualizada a " + estado.getEtiqueta() + ".");
        } catch (ReglaNegocioException ex) {
            redirectAttributes.addFlashAttribute("mensajeError", ex.getMessage());
        }
        return "redirect:/mesas";
    }

    @PostMapping("/{id}/estado-o-eliminar")
    @PreAuthorize("hasRole('ADMIN')")
    public String eliminarOInactivar(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            String msg = mesaService.eliminarOInactivar(id);
            redirectAttributes.addFlashAttribute("mensajeExito", msg);
        } catch (ReglaNegocioException ex) {
            redirectAttributes.addFlashAttribute("mensajeError", ex.getMessage());
        }
        return "redirect:/mesas";
    }
}
