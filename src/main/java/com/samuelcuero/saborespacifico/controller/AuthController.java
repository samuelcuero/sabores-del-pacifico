package com.samuelcuero.saborespacifico.controller;

import com.samuelcuero.saborespacifico.dto.RegistroClienteFormDTO;
import com.samuelcuero.saborespacifico.exception.ReglaNegocioException;
import com.samuelcuero.saborespacifico.service.ClienteService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class AuthController {

    private final ClienteService clienteService;

    public AuthController(ClienteService clienteService) {
        this.clienteService = clienteService;
    }

    @GetMapping("/login")
    public String login(Authentication authentication) {
        if (authentication != null && authentication.isAuthenticated()
                && !"anonymousUser".equals(authentication.getPrincipal())) {
            return "redirect:/dashboard";
        }
        return "auth/login";
    }

    @GetMapping("/registro")
    public String mostrarFormularioRegistro(Model model) {
        model.addAttribute("registroForm", new RegistroClienteFormDTO());
        return "auth/registro";
    }

    @PostMapping("/registro")
    public String procesarRegistro(@Valid @ModelAttribute("registroForm") RegistroClienteFormDTO form,
                                   BindingResult bindingResult,
                                   Model model,
                                   RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            return "auth/registro";
        }
        try {
            clienteService.registrarCuentaPublica(form);
            redirectAttributes.addFlashAttribute("mensajeExito",
                    "Cuenta registrada exitosamente. Ya puedes iniciar sesión con tu usuario '" + form.getUsername() + "'.");
            return "redirect:/login";
        } catch (ReglaNegocioException ex) {
            if (ex.getCampo() != null) {
                bindingResult.rejectValue(ex.getCampo(), "regla.negocio", ex.getMessage());
            }
            model.addAttribute("errorNegocio", ex.getMessage());
            return "auth/registro";
        }
    }

    @GetMapping("/acceso-denegado")
    public String accesoDenegado(Model model) {
        model.addAttribute("mensajeError", "Su rol actual no tiene permisos para acceder a este módulo.");
        return "error/403";
    }
}
