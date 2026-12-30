package com.samuelcuero.saborespacifico.controller;

import com.samuelcuero.saborespacifico.dto.CategoriaFormDTO;
import com.samuelcuero.saborespacifico.exception.ReglaNegocioException;
import com.samuelcuero.saborespacifico.mapper.CatalogoMapper;
import com.samuelcuero.saborespacifico.model.entity.Categoria;
import com.samuelcuero.saborespacifico.service.CategoriaService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/categorias")
@PreAuthorize("hasRole('ADMIN')")
public class CategoriaController {

    private final CategoriaService categoriaService;
    private final CatalogoMapper mapper;

    public CategoriaController(CategoriaService categoriaService, CatalogoMapper mapper) {
        this.categoriaService = categoriaService;
        this.mapper = mapper;
    }

    @GetMapping
    public String listar(Model model) {
        model.addAttribute("categorias", categoriaService.listarTodas());
        return "categorias/lista";
    }

    @GetMapping("/nueva")
    public String nueva(Model model) {
        model.addAttribute("categoriaForm", new CategoriaFormDTO());
        model.addAttribute("modoEdicion", false);
        return "categorias/formulario";
    }

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Long id, Model model) {
        Categoria categoria = categoriaService.obtenerPorId(id);
        model.addAttribute("categoriaForm", mapper.toCategoriaForm(categoria));
        model.addAttribute("modoEdicion", true);
        return "categorias/formulario";
    }

    @PostMapping("/guardar")
    public String guardar(@Valid @ModelAttribute("categoriaForm") CategoriaFormDTO form,
                          BindingResult bindingResult,
                          Model model,
                          RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("modoEdicion", form.getId() != null);
            return "categorias/formulario";
        }
        try {
            categoriaService.guardar(form);
            redirectAttributes.addFlashAttribute("mensajeExito", "Categoría guardada exitosamente.");
            return "redirect:/categorias";
        } catch (ReglaNegocioException ex) {
            if (ex.getCampo() != null) {
                bindingResult.rejectValue(ex.getCampo(), "regla.negocio", ex.getMessage());
            }
            model.addAttribute("errorNegocio", ex.getMessage());
            model.addAttribute("modoEdicion", form.getId() != null);
            return "categorias/formulario";
        }
    }

    @PostMapping("/{id}/estado-o-eliminar")
    public String eliminarOAlternar(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            String resultado = categoriaService.eliminarOAlternarEstado(id);
            redirectAttributes.addFlashAttribute("mensajeExito", resultado);
        } catch (ReglaNegocioException ex) {
            redirectAttributes.addFlashAttribute("mensajeError", ex.getMessage());
        }
        return "redirect:/categorias";
    }
}
