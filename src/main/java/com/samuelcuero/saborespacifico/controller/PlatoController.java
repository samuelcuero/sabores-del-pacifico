package com.samuelcuero.saborespacifico.controller;

import com.samuelcuero.saborespacifico.dto.PlatoFormDTO;
import com.samuelcuero.saborespacifico.exception.ReglaNegocioException;
import com.samuelcuero.saborespacifico.mapper.CatalogoMapper;
import com.samuelcuero.saborespacifico.model.entity.Plato;
import com.samuelcuero.saborespacifico.service.CategoriaService;
import com.samuelcuero.saborespacifico.service.PlatoService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class PlatoController {

    private final PlatoService platoService;
    private final CategoriaService categoriaService;
    private final CatalogoMapper mapper;

    public PlatoController(PlatoService platoService,
                           CategoriaService categoriaService,
                           CatalogoMapper mapper) {
        this.platoService = platoService;
        this.categoriaService = categoriaService;
        this.mapper = mapper;
    }

    @GetMapping("/menu")
    public String verCartaPublica(@RequestParam(required = false) String q,
                                  @RequestParam(required = false) Long categoriaId,
                                  Model model) {
        model.addAttribute("categorias", categoriaService.listarActivas());
        model.addAttribute("platos", platoService.buscar(q, categoriaId, true));
        model.addAttribute("q", q);
        model.addAttribute("categoriaId", categoriaId);
        return "platos/carta";
    }

    @GetMapping("/platos")
    @PreAuthorize("hasAnyRole('ADMIN', 'MESERO', 'COCINA')")
    public String listar(@RequestParam(required = false) String texto,
                         @RequestParam(required = false) Long categoriaId,
                         @RequestParam(defaultValue = "false") boolean soloDisponibles,
                         Model model) {
        model.addAttribute("categorias", categoriaService.listarTodas());
        model.addAttribute("platos", platoService.buscar(texto, categoriaId, soloDisponibles));
        model.addAttribute("texto", texto);
        model.addAttribute("categoriaId", categoriaId);
        model.addAttribute("soloDisponibles", soloDisponibles);
        return "platos/lista";
    }

    @GetMapping("/platos/nuevo")
    @PreAuthorize("hasRole('ADMIN')")
    public String nuevo(Model model) {
        model.addAttribute("platoForm", new PlatoFormDTO());
        model.addAttribute("categorias", categoriaService.listarActivas());
        model.addAttribute("modoEdicion", false);
        return "platos/formulario";
    }

    @GetMapping("/platos/{id}/editar")
    @PreAuthorize("hasRole('ADMIN')")
    public String editar(@PathVariable Long id, Model model) {
        Plato plato = platoService.obtenerPorId(id);
        model.addAttribute("platoForm", mapper.toPlatoForm(plato));
        model.addAttribute("categorias", categoriaService.listarTodas());
        model.addAttribute("modoEdicion", true);
        return "platos/formulario";
    }

    @PostMapping("/platos/guardar")
    @PreAuthorize("hasRole('ADMIN')")
    public String guardar(@Valid @ModelAttribute("platoForm") PlatoFormDTO form,
                          BindingResult bindingResult,
                          Model model,
                          RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("categorias", categoriaService.listarTodas());
            model.addAttribute("modoEdicion", form.getId() != null);
            return "platos/formulario";
        }
        try {
            platoService.guardar(form);
            redirectAttributes.addFlashAttribute("mensajeExito", "Plato guardado correctamente en el menú.");
            return "redirect:/platos";
        } catch (ReglaNegocioException ex) {
            if (ex.getCampo() != null) {
                bindingResult.rejectValue(ex.getCampo(), "regla.negocio", ex.getMessage());
            }
            model.addAttribute("errorNegocio", ex.getMessage());
            model.addAttribute("categorias", categoriaService.listarTodas());
            model.addAttribute("modoEdicion", form.getId() != null);
            return "platos/formulario";
        }
    }

    @PostMapping("/platos/{id}/estado-o-eliminar")
    @PreAuthorize("hasRole('ADMIN')")
    public String eliminarOAlternar(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            String msg = platoService.eliminarOAlternarDisponibilidad(id);
            redirectAttributes.addFlashAttribute("mensajeExito", msg);
        } catch (ReglaNegocioException ex) {
            redirectAttributes.addFlashAttribute("mensajeError", ex.getMessage());
        }
        return "redirect:/platos";
    }
}
