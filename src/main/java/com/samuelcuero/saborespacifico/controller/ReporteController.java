package com.samuelcuero.saborespacifico.controller;

import com.samuelcuero.saborespacifico.dto.PlatoMasVendidoDTO;
import com.samuelcuero.saborespacifico.dto.VentaDiariaDTO;
import com.samuelcuero.saborespacifico.model.enums.MetodoPago;
import com.samuelcuero.saborespacifico.service.ReporteService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/reportes")
@PreAuthorize("hasRole('ADMIN')")
public class ReporteController {

    private final ReporteService reporteService;

    public ReporteController(ReporteService reporteService) {
        this.reporteService = reporteService;
    }

    @GetMapping
    public String verReportes(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaInicio,
                              @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaFin,
                              Model model) {
        LocalDate[] rango = normalizarRango(fechaInicio, fechaFin);
        LocalDate inicio = rango[0];
        LocalDate fin = rango[1];

        List<VentaDiariaDTO> ventasDiarias = reporteService.obtenerVentasDiarias(inicio, fin);
        List<PlatoMasVendidoDTO> platosMasVendidos = reporteService.obtenerPlatosMasVendidos(inicio, fin);
        Map<MetodoPago, BigDecimal> porMetodoPago = reporteService.obtenerRecaudoPorMetodoPago(inicio, fin);

        BigDecimal granTotalPeriodo = ventasDiarias.stream()
                .map(VentaDiariaDTO::getTotalRecaudado)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        long totalPedidosPeriodo = ventasDiarias.stream()
                .mapToLong(VentaDiariaDTO::getCantidadPedidos)
                .sum();

        model.addAttribute("fechaInicio", inicio);
        model.addAttribute("fechaFin", fin);
        model.addAttribute("ventasDiarias", ventasDiarias);
        model.addAttribute("platosMasVendidos", platosMasVendidos);
        model.addAttribute("porMetodoPago", porMetodoPago);
        model.addAttribute("granTotalPeriodo", granTotalPeriodo);
        model.addAttribute("totalPedidosPeriodo", totalPedidosPeriodo);
        return "reportes/index";
    }

    @GetMapping("/exportar/ventas.csv")
    public ResponseEntity<byte[]> exportarVentasCsv(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaInicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaFin) {
        LocalDate[] rango = normalizarRango(fechaInicio, fechaFin);
        LocalDate inicio = rango[0];
        LocalDate fin = rango[1];

        List<VentaDiariaDTO> ventas = reporteService.obtenerVentasDiarias(inicio, fin);
        StringBuilder sb = new StringBuilder("\uFEFF");
        sb.append("Fecha,Total Pedidos,Pedidos Salon,Pedidos Domicilio,Ingresos Salon (COP),Ingresos Domicilio (COP),Total Recaudado (COP),Ticket Promedio (COP)\n");

        for (VentaDiariaDTO v : ventas) {
            sb.append(v.getFecha()).append(',')
                    .append(v.getCantidadPedidos()).append(',')
                    .append(v.getPedidosMesa()).append(',')
                    .append(v.getPedidosDomicilio()).append(',')
                    .append(v.getTotalMesa()).append(',')
                    .append(v.getTotalDomicilio()).append(',')
                    .append(v.getTotalRecaudado()).append(',')
                    .append(v.getTicketPromedio()).append('\n');
        }

        String filename = "ventas_diarias_" + inicio + "_a_" + fin + ".csv";
        return construirRespuestaCsv(filename, sb.toString());
    }

    @GetMapping("/exportar/platos.csv")
    public ResponseEntity<byte[]> exportarPlatosCsv(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaInicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaFin) {
        LocalDate[] rango = normalizarRango(fechaInicio, fechaFin);
        LocalDate inicio = rango[0];
        LocalDate fin = rango[1];

        List<PlatoMasVendidoDTO> platos = reporteService.obtenerPlatosMasVendidos(inicio, fin);
        StringBuilder sb = new StringBuilder("\uFEFF");
        sb.append("Posicion,Codigo,Plato,Categoria,Unidades Vendidas,Ingresos Generados (COP)\n");

        int pos = 1;
        for (PlatoMasVendidoDTO p : platos) {
            sb.append(pos++).append(',')
                    .append(escaparCsv(p.getCodigo())).append(',')
                    .append(escaparCsv(p.getNombrePlato())).append(',')
                    .append(escaparCsv(p.getNombreCategoria())).append(',')
                    .append(p.getUnidadesVendidas()).append(',')
                    .append(p.getIngresosGenerados()).append('\n');
        }

        String filename = "platos_mas_vendidos_" + inicio + "_a_" + fin + ".csv";
        return construirRespuestaCsv(filename, sb.toString());
    }

    private LocalDate[] normalizarRango(LocalDate fechaInicio, LocalDate fechaFin) {
        LocalDate fin = fechaFin != null ? fechaFin : LocalDate.now();
        LocalDate inicio = fechaInicio != null ? fechaInicio : fin.minusDays(7);
        if (inicio.isAfter(fin)) {
            LocalDate tmp = inicio;
            inicio = fin;
            fin = tmp;
        }
        return new LocalDate[]{inicio, fin};
    }

    private String escaparCsv(String valor) {
        if (valor == null) {
            return "";
        }
        if (valor.contains(",") || valor.contains("\"") || valor.contains("\n")) {
            return "\"" + valor.replace("\"", "\"\"") + "\"";
        }
        return valor;
    }

    private ResponseEntity<byte[]> construirRespuestaCsv(String filename, String contenido) {
        MediaType csvUtf8 = new MediaType("text", "csv", StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(csvUtf8)
                .body(contenido.getBytes(StandardCharsets.UTF_8));
    }
}
