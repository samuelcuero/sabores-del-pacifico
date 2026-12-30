package com.samuelcuero.saborespacifico.controller;

import com.samuelcuero.saborespacifico.dto.PagoFormDTO;
import com.samuelcuero.saborespacifico.exception.ReglaNegocioException;
import com.samuelcuero.saborespacifico.model.entity.Cliente;
import com.samuelcuero.saborespacifico.model.entity.Pago;
import com.samuelcuero.saborespacifico.model.entity.Pedido;
import com.samuelcuero.saborespacifico.model.entity.Usuario;
import com.samuelcuero.saborespacifico.model.enums.MetodoPago;
import com.samuelcuero.saborespacifico.model.enums.RolUsuario;
import com.samuelcuero.saborespacifico.service.ClienteService;
import com.samuelcuero.saborespacifico.service.PagoService;
import com.samuelcuero.saborespacifico.service.PedidoService;
import com.samuelcuero.saborespacifico.service.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/pagos")
public class PagoController {

    private final PagoService pagoService;
    private final PedidoService pedidoService;
    private final UsuarioService usuarioService;
    private final ClienteService clienteService;

    public PagoController(PagoService pagoService,
                          PedidoService pedidoService,
                          UsuarioService usuarioService,
                          ClienteService clienteService) {
        this.pagoService = pagoService;
        this.pedidoService = pedidoService;
        this.usuarioService = usuarioService;
        this.clienteService = clienteService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'MESERO')")
    public String listar(Model model) {
        model.addAttribute("pagos", pagoService.listarTodos());
        return "pagos/lista";
    }

    @GetMapping("/nuevo")
    @PreAuthorize("hasAnyRole('ADMIN', 'MESERO', 'DOMICILIARIO')")
    public String mostrarFormulario(@RequestParam Long pedidoId, Model model) {
        Pedido pedido = pedidoService.obtenerCompletoPorId(pedidoId);
        PagoFormDTO form = new PagoFormDTO();
        form.setPedidoId(pedido.getId());
        form.setMontoRecibido(pedido.getTotal());

        model.addAttribute("pedido", pedido);
        model.addAttribute("pagoForm", form);
        model.addAttribute("metodosPago", MetodoPago.values());
        return "pagos/formulario";
    }

    @PostMapping("/registrar")
    @PreAuthorize("hasAnyRole('ADMIN', 'MESERO', 'DOMICILIARIO')")
    public String registrar(@Valid @ModelAttribute("pagoForm") PagoFormDTO form,
                            BindingResult bindingResult,
                            Authentication authentication,
                            Model model,
                            RedirectAttributes redirectAttributes) {
        Pedido pedido = pedidoService.obtenerCompletoPorId(form.getPedidoId());
        if (bindingResult.hasErrors()) {
            model.addAttribute("pedido", pedido);
            model.addAttribute("metodosPago", MetodoPago.values());
            return "pagos/formulario";
        }

        Usuario actor = usuarioService.obtenerPorUsername(authentication.getName());
        try {
            Pago pago = pagoService.registrarPago(form, actor);
            redirectAttributes.addFlashAttribute("mensajeExito",
                    "Pago registrado exitosamente (Ref: " + pago.getReferenciaTransaccion()
                            + "). Cambio a devolver: $" + pago.getCambio() + ".");
            return "redirect:/pagos/" + pago.getId();
        } catch (ReglaNegocioException ex) {
            if (ex.getCampo() != null) {
                bindingResult.rejectValue(ex.getCampo(), "regla.negocio", ex.getMessage());
            }
            model.addAttribute("errorNegocio", ex.getMessage());
            model.addAttribute("pedido", pedido);
            model.addAttribute("metodosPago", MetodoPago.values());
            return "pagos/formulario";
        }
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MESERO', 'DOMICILIARIO', 'CLIENTE')")
    public String comprobante(@PathVariable Long id,
                              Authentication authentication,
                              Model model) {
        Usuario actor = usuarioService.obtenerPorUsername(authentication.getName());
        Pago pago = pagoService.obtenerPorId(id);
        Pedido pedido = pedidoService.obtenerCompletoPorId(pago.getPedido().getId());

        if (actor.getRol() == RolUsuario.CLIENTE) {
            Cliente c = clienteService.buscarPorUsuarioId(actor.getId())
                    .orElseThrow(() -> new AccessDeniedException("Sin ficha de cliente"));
            if (pedido.getCliente() == null || !pedido.getCliente().getId().equals(c.getId())) {
                throw new AccessDeniedException("No tiene permiso para ver este comprobante.");
            }
        }

        model.addAttribute("pago", pago);
        model.addAttribute("pedido", pedido);
        return "pagos/comprobante";
    }
}
