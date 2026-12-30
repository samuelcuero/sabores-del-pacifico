package com.samuelcuero.saborespacifico.controller;

import com.samuelcuero.saborespacifico.model.entity.Pedido;
import com.samuelcuero.saborespacifico.model.enums.EstadoPedido;
import com.samuelcuero.saborespacifico.service.PedidoService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.List;

@Controller
@RequestMapping("/cocina")
@PreAuthorize("hasAnyRole('ADMIN', 'COCINA', 'MESERO')")
public class CocinaController {

    private final PedidoService pedidoService;

    public CocinaController(PedidoService pedidoService) {
        this.pedidoService = pedidoService;
    }

    @GetMapping
    public String tablero(Model model) {
        List<Pedido> todos = pedidoService.listarTableroCocina();
        model.addAttribute("recibidos", todos.stream().filter(p -> p.getEstado() == EstadoPedido.RECIBIDO).toList());
        model.addAttribute("enPreparacion", todos.stream().filter(p -> p.getEstado() == EstadoPedido.EN_PREPARACION).toList());
        model.addAttribute("listos", todos.stream().filter(p -> p.getEstado() == EstadoPedido.LISTO).toList());
        return "cocina/tablero";
    }
}
