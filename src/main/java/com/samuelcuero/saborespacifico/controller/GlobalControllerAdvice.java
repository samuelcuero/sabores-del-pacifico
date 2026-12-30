package com.samuelcuero.saborespacifico.controller;

import com.samuelcuero.saborespacifico.exception.RecursoNoEncontradoException;
import com.samuelcuero.saborespacifico.model.entity.Usuario;
import com.samuelcuero.saborespacifico.service.UsuarioService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.ResponseStatus;

@ControllerAdvice
public class GlobalControllerAdvice {

    private final UsuarioService usuarioService;
    private final String nombreRestaurante;

    public GlobalControllerAdvice(UsuarioService usuarioService,
                                  @Value("${app.restaurante.nombre:Sabores del Pacífico}") String nombreRestaurante) {
        this.usuarioService = usuarioService;
        this.nombreRestaurante = nombreRestaurante;
    }

    @ModelAttribute("nombreRestaurante")
    public String nombreRestaurante() {
        return nombreRestaurante;
    }

    @ModelAttribute("usuarioActual")
    public Usuario usuarioActual(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())) {
            return null;
        }
        try {
            return usuarioService.obtenerPorUsername(authentication.getName());
        } catch (Exception ignored) {
            return null;
        }
    }

    @ExceptionHandler(RecursoNoEncontradoException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String manejarNoEncontrado(RecursoNoEncontradoException ex, Model model) {
        model.addAttribute("mensajeError", ex.getMessage());
        return "error/404";
    }

    @ExceptionHandler(AccessDeniedException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public String manejarAccesoDenegado(AccessDeniedException ex, Model model) {
        model.addAttribute("mensajeError", "No cuenta con permisos suficientes para realizar esta operación.");
        return "error/403";
    }
}
