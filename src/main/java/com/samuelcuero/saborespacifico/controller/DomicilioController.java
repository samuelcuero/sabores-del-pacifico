package com.samuelcuero.saborespacifico.controller;

import com.samuelcuero.saborespacifico.exception.ReglaNegocioException;
import com.samuelcuero.saborespacifico.model.entity.Pedido;
import com.samuelcuero.saborespacifico.model.entity.Usuario;
import com.samuelcuero.saborespacifico.model.enums.EstadoPedido;
import com.samuelcuero.saborespacifico.model.enums.RolUsuario;
import com.samuelcuero.saborespacifico.service.PedidoService;
import com.samuelcuero.saborespacifico.service.UsuarioService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/domicilios")
@PreAuthorize("hasAnyRole('ADMIN', 'MESERO', 'DOMICILIARIO')")
public class DomicilioController {

    private final PedidoService pedidoService;
    private final UsuarioService usuarioService;

    public DomicilioController(PedidoService pedidoService, UsuarioService usuarioService) {
        this.pedidoService = pedidoService;
        this.usuarioService = usuarioService;
    }

    @GetMapping
    public String listar(@RequestParam(required = false) EstadoPedido estado,
                         Authentication authentication,
                         Model model) {
        Usuario actor = usuarioService.obtenerPorUsername(authentication.getName());
        Long filtroDomiciliario = actor.getRol() == RolUsuario.DOMICILIARIO ? actor.getId() : null;

        model.addAttribute("domicilios", pedidoService.listarDomicilios(filtroDomiciliario, estado));
        model.addAttribute("domiciliarios", usuarioService.listarActivosPorRol(RolUsuario.DOMICILIARIO));
        model.addAttribute("estadosPedido", EstadoPedido.values());
        model.addAttribute("estado", estado);
        return "domicilios/lista";
    }

    @PostMapping("/{pedidoId}/asignar")
    @PreAuthorize("hasAnyRole('ADMIN', 'MESERO')")
    public String asignar(@PathVariable Long pedidoId,
                          @RequestParam Long domiciliarioId,
                          Authentication authentication,
                          RedirectAttributes redirectAttributes) {
        Usuario actor = usuarioService.obtenerPorUsername(authentication.getName());
        try {
            Pedido p = pedidoService.asignarDomiciliario(pedidoId, domiciliarioId, actor);
            redirectAttributes.addFlashAttribute("mensajeExito",
                    "Domiciliario '" + p.getDomiciliario().getNombreCompleto() + "' asignado al pedido " + p.getNumeroPedido() + ".");
        } catch (ReglaNegocioException ex) {
            redirectAttributes.addFlashAttribute("mensajeError", ex.getMessage());
        }
        return "redirect:/domicilios";
    }
}
