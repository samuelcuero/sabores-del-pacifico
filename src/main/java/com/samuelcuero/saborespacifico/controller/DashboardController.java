package com.samuelcuero.saborespacifico.controller;

import com.samuelcuero.saborespacifico.model.entity.Cliente;
import com.samuelcuero.saborespacifico.model.entity.Usuario;
import com.samuelcuero.saborespacifico.model.enums.RolUsuario;
import com.samuelcuero.saborespacifico.service.*;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.time.LocalDate;
import java.util.Collections;
import java.util.Optional;

@Controller
public class DashboardController {

    private final ReporteService reporteService;
    private final UsuarioService usuarioService;
    private final ClienteService clienteService;
    private final PedidoService pedidoService;
    private final ReservaService reservaService;
    private final PlatoService platoService;
    private final CategoriaService categoriaService;

    public DashboardController(ReporteService reporteService,
                               UsuarioService usuarioService,
                               ClienteService clienteService,
                               PedidoService pedidoService,
                               ReservaService reservaService,
                               PlatoService platoService,
                               CategoriaService categoriaService) {
        this.reporteService = reporteService;
        this.usuarioService = usuarioService;
        this.clienteService = clienteService;
        this.pedidoService = pedidoService;
        this.reservaService = reservaService;
        this.platoService = platoService;
        this.categoriaService = categoriaService;
    }

    @GetMapping("/")
    public String inicio(Model model) {
        model.addAttribute("categorias", categoriaService.listarActivas());
        model.addAttribute("platosDestacados", platoService.listarDisponiblesConStock().stream().limit(6).toList());
        return "home/index";
    }

    @GetMapping("/dashboard")
    public String dashboard(Authentication authentication, Model model) {
        Usuario usuario = usuarioService.obtenerPorUsername(authentication.getName());
        model.addAttribute("resumen", reporteService.obtenerResumenDashboard());

        if (usuario.getRol() == RolUsuario.CLIENTE) {
            Optional<Cliente> optCliente = clienteService.buscarPorUsuarioId(usuario.getId());
            if (optCliente.isPresent()) {
                Cliente cliente = optCliente.get();
                model.addAttribute("misReservas", reservaService.buscar(null, null, cliente.getId()));
                model.addAttribute("misPedidos", pedidoService.buscarPedidos(null, null, cliente.getId(), null, null, null));
            } else {
                model.addAttribute("misReservas", Collections.emptyList());
                model.addAttribute("misPedidos", Collections.emptyList());
            }
        } else if (usuario.getRol() == RolUsuario.COCINA) {
            model.addAttribute("pedidosCocina", pedidoService.listarTableroCocina());
        } else if (usuario.getRol() == RolUsuario.DOMICILIARIO) {
            model.addAttribute("misDomicilios", pedidoService.listarDomicilios(usuario.getId(), null));
        } else {
            model.addAttribute("pedidosRecientes", pedidoService.buscarPedidos(
                    null, null, null, null, LocalDate.now().minusDays(2), LocalDate.now()
            ));
        }

        return "dashboard/index";
    }
}
