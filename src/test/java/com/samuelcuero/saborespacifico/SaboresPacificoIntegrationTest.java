package com.samuelcuero.saborespacifico;

import com.samuelcuero.saborespacifico.model.entity.*;
import com.samuelcuero.saborespacifico.model.enums.*;
import com.samuelcuero.saborespacifico.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class SaboresPacificoIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private ClienteRepository clienteRepository;

    @Autowired
    private CategoriaRepository categoriaRepository;

    @Autowired
    private PlatoRepository platoRepository;

    @Autowired
    private MesaRepository mesaRepository;

    @Autowired
    private ReservaRepository reservaRepository;

    @Autowired
    private PedidoRepository pedidoRepository;

    @Autowired
    private PagoRepository pagoRepository;

    @Autowired
    private HistorialEstadoPedidoRepository historialRepository;

    private Usuario admin;
    private Usuario mesero;
    private Usuario cocina;
    private Usuario domiciliario;
    private Usuario usuarioCliente;
    private Cliente cliente1;
    private Categoria catFuertes;
    private Categoria catBebidas;
    private Plato platoEncocado;
    private Plato platoLimonada;
    private Plato platoStockBajo;
    private Mesa mesaPeque;
    private Mesa mesaFamiliar;

    @BeforeEach
    void prepararDatosBase() {
        historialRepository.deleteAll();
        pagoRepository.deleteAll();
        pedidoRepository.deleteAll();
        reservaRepository.deleteAll();
        platoRepository.deleteAll();
        categoriaRepository.deleteAll();
        mesaRepository.deleteAll();
        clienteRepository.deleteAll();
        usuarioRepository.deleteAll();

        admin = crearUsuario("admin", "Admin123*", "Luz Marina Valencia", "admin@saborespacifico.com", RolUsuario.ADMIN, true);
        mesero = crearUsuario("mesero1", "Mesero123*", "Jhon Mosquera", "mesero@saborespacifico.com", RolUsuario.MESERO, true);
        cocina = crearUsuario("cocina1", "Cocina123*", "Chef Zully", "cocina@saborespacifico.com", RolUsuario.COCINA, true);
        domiciliario = crearUsuario("domicilio1", "Domicilio123*", "Brayan Sinisterra", "domicilio@saborespacifico.com", RolUsuario.DOMICILIARIO, true);
        usuarioCliente = crearUsuario("cliente1", "Cliente123*", "Camila Hinestroza", "camila@ejemplo.com", RolUsuario.CLIENTE, true);
        crearUsuario("inactivo1", "Mesero123*", "Cuenta Inactiva", "inactivo@saborespacifico.com", RolUsuario.MESERO, false);

        cliente1 = new Cliente();
        cliente1.setUsuario(usuarioCliente);
        cliente1.setDocumento("1111789456");
        cliente1.setNombreCompleto("Camila Hinestroza");
        cliente1.setTelefono("3154829101");
        cliente1.setEmail("camila@ejemplo.com");
        cliente1.setDireccion("Av. Simón Bolívar # 14-28");
        cliente1.setActivo(true);
        cliente1 = clienteRepository.save(cliente1);

        catFuertes = new Categoria();
        catFuertes.setNombre("Platos Fuertes del Pacífico");
        catFuertes.setOrdenVisual(1);
        catFuertes.setActiva(true);
        catFuertes = categoriaRepository.save(catFuertes);

        catBebidas = new Categoria();
        catBebidas.setNombre("Bebidas Tradicionales");
        catBebidas.setOrdenVisual(2);
        catBebidas.setActiva(true);
        catBebidas = categoriaRepository.save(catBebidas);

        platoEncocado = crearPlato(catFuertes, "PLT-001", "Encocado de Pargo Rojo", new BigDecimal("42000.00"), 15);
        platoLimonada = crearPlato(catBebidas, "BEB-002", "Limonada de Coco", new BigDecimal("11000.00"), 20);
        platoStockBajo = crearPlato(catFuertes, "PLT-003", "Cazuela Suprema de Mariscos", new BigDecimal("46000.00"), 2);

        mesaPeque = crearMesa("M-01", 2, "Salón Principal", EstadoMesa.DISPONIBLE);
        mesaFamiliar = crearMesa("M-04", 6, "Terraza Marina", EstadoMesa.DISPONIBLE);
    }

    @Test
    @Order(1)
    @DisplayName("CP-01: Acceso correcto con credenciales válidas y cierre de sesión con CSRF")
    void cp01_accesoCorrectoYCierreSesion() throws Exception {
        mockMvc.perform(formLogin("/login").user("admin").password("Admin123*"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/dashboard"))
                .andExpect(authenticated().withUsername("admin").withRoles("ADMIN"));

        mockMvc.perform(get("/dashboard").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Panel Operativo")));

        mockMvc.perform(post("/logout").with(user("admin").roles("ADMIN")).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?logout=true"))
                .andExpect(unauthenticated());
    }

    @Test
    @Order(2)
    @DisplayName("CP-02: Acceso incorrecto por clave errónea o cuenta desactivada")
    void cp02_accesoIncorrectoYUsuarioInactivo() throws Exception {
        mockMvc.perform(formLogin("/login").user("admin").password("ClaveIncorrecta999"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?error=true"))
                .andExpect(unauthenticated());

        mockMvc.perform(formLogin("/login").user("inactivo1").password("Mesero123*"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?error=true"))
                .andExpect(unauthenticated());
    }

    @Test
    @Order(3)
    @DisplayName("CP-03: Acceso denegado por rol (HTTP 403) y rechazo de formularios sin CSRF")
    void cp03_accesoDenegadoPorRolYProteccionCsrf() throws Exception {
        // Cocina no puede acceder a reportes ni gestion de usuarios
        mockMvc.perform(get("/reportes").with(user("cocina1").roles("COCINA")))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/usuarios").with(user("cocina1").roles("COCINA")))
                .andExpect(status().isForbidden());

        // Cliente no puede crear platos del menu
        mockMvc.perform(post("/platos/guardar")
                        .with(user("cliente1").roles("CLIENTE"))
                        .with(csrf())
                        .param("codigo", "PLT-999")
                        .param("nombre", "Intento No Autorizado"))
                .andExpect(status().isForbidden());

        // Peticion POST modificadora sin token CSRF es rechazada en servidor
        mockMvc.perform(post("/categorias/guardar")
                        .with(user("admin").roles("ADMIN"))
                        .param("nombre", "Nueva Categoria Sin CSRF")
                        .param("ordenVisual", "5"))
                .andExpect(status().isForbidden());
    }

    @Test
    @Order(4)
    @DisplayName("CP-04: Registro válido de plato en catálogo y auto-registro público de cliente con hash BCrypt")
    void cp04_registroValidoCatalogoYCliente() throws Exception {
        mockMvc.perform(post("/platos/guardar")
                        .with(user("admin").roles("ADMIN"))
                        .with(csrf())
                        .param("categoriaId", catFuertes.getId().toString())
                        .param("codigo", "plt-010")
                        .param("nombre", "Arroz Atollado del Litoral")
                        .param("descripcion", "Arroz meloso con frutos del mar")
                        .param("precio", "39000.00")
                        .param("stock", "18")
                        .param("stockMinimo", "5")
                        .param("tiempoPreparacionMin", "20")
                        .param("disponible", "true"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/platos"));

        Plato creado = platoRepository.findByCodigoIgnoreCase("PLT-010").orElseThrow();
        assertThat(creado.getPrecio()).isEqualByComparingTo("39000.00");
        assertThat(creado.getStock()).isEqualTo(18);

        mockMvc.perform(post("/registro")
                        .with(csrf())
                        .param("username", "nuevocliente")
                        .param("password", "Segura2026*")
                        .param("confirmarPassword", "Segura2026*")
                        .param("documento", "1087990112")
                        .param("nombreCompleto", "Carlos Andrés Mina")
                        .param("telefono", "3167788990")
                        .param("email", "carlos.mina@ejemplo.com")
                        .param("direccion", "Barrio Lleras Calle 3 # 10-20"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        Usuario usrNuevo = usuarioRepository.findByUsernameIgnoreCase("nuevocliente").orElseThrow();
        assertThat(usrNuevo.getPasswordHash()).startsWith("$2a$");
        assertThat(passwordEncoder.matches("Segura2026*", usrNuevo.getPasswordHash())).isTrue();
    }

    @Test
    @Order(5)
    @DisplayName("CP-05: Entrada inválida muestra errores comprensibles y conserva datos válidos en formulario")
    void cp05_entradaInvalidaConservaDatosValidos() throws Exception {
        MvcResult res = mockMvc.perform(post("/platos/guardar")
                        .with(user("admin").roles("ADMIN"))
                        .with(csrf())
                        .param("categoriaId", catFuertes.getId().toString())
                        .param("codigo", "PLT-777")
                        .param("nombre", "Sancocho de Ñato Tradicional")
                        .param("precio", "100.00") // menor al minimo de $500
                        .param("stock", "-4")      // negativo invalido
                        .param("stockMinimo", "5")
                        .param("tiempoPreparacionMin", "15"))
                .andExpect(status().isOk())
                .andExpect(view().name("platos/formulario"))
                .andExpect(model().attributeHasFieldErrors("platoForm", "precio", "stock"))
                .andReturn();

        String html = org.springframework.web.util.HtmlUtils.htmlUnescape(
                res.getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8)
        );
        assertThat(html).contains("Sancocho de Ñato Tradicional");
        assertThat(html).contains("PLT-777");
        assertThat(platoRepository.findByCodigoIgnoreCase("PLT-777")).isEmpty();
    }

    @Test
    @Order(6)
    @DisplayName("CP-06: Edición persistida de catálogo (actualización de precio y stock de un plato)")
    void cp06_edicionPersistidaDePlato() throws Exception {
        mockMvc.perform(post("/platos/guardar")
                        .with(user("admin").roles("ADMIN"))
                        .with(csrf())
                        .param("id", platoEncocado.getId().toString())
                        .param("categoriaId", catFuertes.getId().toString())
                        .param("codigo", platoEncocado.getCodigo())
                        .param("nombre", "Encocado Especial de Pargo Rojo")
                        .param("descripcion", "Receta actualizada")
                        .param("precio", "45000.00")
                        .param("stock", "25")
                        .param("stockMinimo", "5")
                        .param("tiempoPreparacionMin", "25")
                        .param("disponible", "true"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/platos"));

        Plato actualizado = platoRepository.findById(platoEncocado.getId()).orElseThrow();
        assertThat(actualizado.getNombre()).isEqualTo("Encocado Especial de Pargo Rojo");
        assertThat(actualizado.getPrecio()).isEqualByComparingTo("45000.00");
        assertThat(actualizado.getStock()).isEqualTo(25);
    }

    @Test
    @Order(7)
    @DisplayName("CP-07: Flujo principal exitoso en Mesa (Reserva -> Pedido 2 ítems -> Cocina -> Pago -> Reporte)")
    void cp07_flujoPrincipalCompletoEnMesa() throws Exception {
        // 1. Reservar mesa familiar para mañana
        LocalDate manana = LocalDate.now().plusDays(1);
        mockMvc.perform(post("/reservas/guardar")
                        .with(user("mesero1").roles("MESERO"))
                        .with(csrf())
                        .param("clienteId", cliente1.getId().toString())
                        .param("mesaId", mesaFamiliar.getId().toString())
                        .param("fechaReserva", manana.toString())
                        .param("horaReserva", "13:30")
                        .param("numeroPersonas", "4")
                        .param("observaciones", "Almuerzo de negocios"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/reservas"));

        Reserva reserva = reservaRepository.findAll().get(0);
        assertThat(reserva.getEstado()).isEqualTo(EstadoReserva.CONFIRMADA);

        // 2. Abrir pedido en mesa desde la reserva con 2 items (2x Encocado $42.000 + 2x Limonada $11.000 = $106.000)
        mockMvc.perform(post("/pedidos/guardar")
                        .with(user("mesero1").roles("MESERO"))
                        .with(csrf())
                        .param("tipo", "MESA")
                        .param("reservaId", reserva.getId().toString())
                        .param("mesaId", mesaFamiliar.getId().toString())
                        .param("clienteId", cliente1.getId().toString())
                        .param("items[0].platoId", platoEncocado.getId().toString())
                        .param("items[0].cantidad", "2")
                        .param("items[0].notas", "Poco picante")
                        .param("items[1].platoId", platoLimonada.getId().toString())
                        .param("items[1].cantidad", "2"))
                .andExpect(status().is3xxRedirection());

        Pedido pedido = pedidoRepository.findAll().get(0);
        assertThat(pedido.getEstado()).isEqualTo(EstadoPedido.RECIBIDO);
        assertThat(pedido.getTotal()).isEqualByComparingTo("106000.00");
        assertThat(mesaRepository.findById(mesaFamiliar.getId()).orElseThrow().getEstado()).isEqualTo(EstadoMesa.OCUPADA);
        assertThat(reservaRepository.findById(reserva.getId()).orElseThrow().getEstado()).isEqualTo(EstadoReserva.CUMPLIDA);
        assertThat(platoRepository.findById(platoEncocado.getId()).orElseThrow().getStock()).isEqualTo(13);

        // 3. Cocina avanza RECIBIDO -> EN_PREPARACION -> LISTO
        mockMvc.perform(get("/cocina").with(user("cocina1").roles("COCINA")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(pedido.getNumeroPedido())));

        mockMvc.perform(post("/pedidos/" + pedido.getId() + "/cambiar-estado")
                        .with(user("cocina1").roles("COCINA"))
                        .with(csrf())
                        .param("nuevoEstado", "EN_PREPARACION")
                        .param("origen", "cocina"))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(post("/pedidos/" + pedido.getId() + "/cambiar-estado")
                        .with(user("cocina1").roles("COCINA"))
                        .with(csrf())
                        .param("nuevoEstado", "LISTO")
                        .param("origen", "cocina"))
                .andExpect(status().is3xxRedirection());

        // 4. Mesero sirve en mesa (LISTO -> ENTREGADO)
        mockMvc.perform(post("/pedidos/" + pedido.getId() + "/cambiar-estado")
                        .with(user("mesero1").roles("MESERO"))
                        .with(csrf())
                        .param("nuevoEstado", "ENTREGADO"))
                .andExpect(status().is3xxRedirection());

        // 5. Registrar pago en efectivo ($110.000 -> cambio $4.000) y liberar mesa
        mockMvc.perform(post("/pagos/registrar")
                        .with(user("mesero1").roles("MESERO"))
                        .with(csrf())
                        .param("pedidoId", pedido.getId().toString())
                        .param("metodoPago", "EFECTIVO")
                        .param("montoRecibido", "110000.00")
                        .param("observaciones", "Pago completo en salón"))
                .andExpect(status().is3xxRedirection());

        Pedido cerrado = pedidoRepository.findCompletoById(pedido.getId()).orElseThrow();
        assertThat(cerrado.getEstado()).isEqualTo(EstadoPedido.PAGADO);
        assertThat(cerrado.getPago().getCambio()).isEqualByComparingTo("4000.00");
        assertThat(mesaRepository.findById(mesaFamiliar.getId()).orElseThrow().getEstado()).isEqualTo(EstadoMesa.DISPONIBLE);

        // 6. Comprobar reporte consolidado de ventas diarias y platos mas vendidos
        mockMvc.perform(get("/reportes").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("106.000")))
                .andExpect(content().string(containsString("Encocado de Pargo Rojo")));
    }

    @Test
    @Order(8)
    @DisplayName("CP-08: Flujo completo de Pedido a Domicilio (Cliente -> Cocina -> Domiciliario -> Pago)")
    void cp08_flujoCompletoPedidoDomicilio() throws Exception {
        // 1. Cliente registra pedido a domicilio (1x Encocado $42.000 + $5.000 domicilio = $47.000)
        mockMvc.perform(post("/pedidos/guardar")
                        .with(user("cliente1").roles("CLIENTE"))
                        .with(csrf())
                        .param("tipo", "DOMICILIO")
                        .param("direccionEntrega", "Av. Simón Bolívar # 14-28")
                        .param("telefonoContacto", "3154829101")
                        .param("items[0].platoId", platoEncocado.getId().toString())
                        .param("items[0].cantidad", "1"))
                .andExpect(status().is3xxRedirection());

        Pedido domicilio = pedidoRepository.findAll().get(0);
        assertThat(domicilio.getTipo()).isEqualTo(TipoPedido.DOMICILIO);
        assertThat(domicilio.getCostoDomicilio()).isEqualByComparingTo("5000.00");
        assertThat(domicilio.getTotal()).isEqualByComparingTo("47000.00");

        // 2. Mesero asigna domiciliario
        mockMvc.perform(post("/domicilios/" + domicilio.getId() + "/asignar")
                        .with(user("mesero1").roles("MESERO"))
                        .with(csrf())
                        .param("domiciliarioId", domiciliario.getId().toString()))
                .andExpect(status().is3xxRedirection());

        // 3. Cocina prepara y deja LISTO
        mockMvc.perform(post("/pedidos/" + domicilio.getId() + "/cambiar-estado")
                        .with(user("cocina1").roles("COCINA")).with(csrf())
                        .param("nuevoEstado", "EN_PREPARACION"))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(post("/pedidos/" + domicilio.getId() + "/cambiar-estado")
                        .with(user("cocina1").roles("COCINA")).with(csrf())
                        .param("nuevoEstado", "LISTO"))
                .andExpect(status().is3xxRedirection());

        // 4. Domiciliario entrega y recauda por transferencia electrónica
        mockMvc.perform(post("/pedidos/" + domicilio.getId() + "/cambiar-estado")
                        .with(user("domicilio1").roles("DOMICILIARIO")).with(csrf())
                        .param("nuevoEstado", "ENTREGADO")
                        .param("origen", "domicilios"))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(post("/pagos/registrar")
                        .with(user("domicilio1").roles("DOMICILIARIO")).with(csrf())
                        .param("pedidoId", domicilio.getId().toString())
                        .param("metodoPago", "TRANSFERENCIA")
                        .param("montoRecibido", "47000.00"))
                .andExpect(status().is3xxRedirection());

        Pedido pagado = pedidoRepository.findCompletoById(domicilio.getId()).orElseThrow();
        assertThat(pagado.getEstado()).isEqualTo(EstadoPedido.PAGADO);

        // El cliente titular puede visualizar su comprobante
        mockMvc.perform(get("/pagos/" + pagado.getPago().getId())
                        .with(user("cliente1").roles("CLIENTE")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("47.000")));
    }

    @Test
    @Order(9)
    @DisplayName("CP-09: Reglas de negocio rechazadas (stock insuficiente, exceso de aforo y pago prematuro)")
    void cp09_reglasDeNegocioRechazadas() throws Exception {
        // 9a. Solicitar 5 unidades de Cazuela cuando solo hay 2 en stock
        mockMvc.perform(post("/pedidos/guardar")
                        .with(user("mesero1").roles("MESERO"))
                        .with(csrf())
                        .param("tipo", "MESA")
                        .param("mesaId", mesaFamiliar.getId().toString())
                        .param("items[0].platoId", platoStockBajo.getId().toString())
                        .param("items[0].cantidad", "5"))
                .andExpect(status().isOk())
                .andExpect(view().name("pedidos/formulario"))
                .andExpect(content().string(containsString("Stock insuficiente")));

        assertThat(platoRepository.findById(platoStockBajo.getId()).orElseThrow().getStock()).isEqualTo(2);

        // 9b. Reservar mesa de 2 personas para 6 comensales
        mockMvc.perform(post("/reservas/guardar")
                        .with(user("mesero1").roles("MESERO"))
                        .with(csrf())
                        .param("clienteId", cliente1.getId().toString())
                        .param("mesaId", mesaPeque.getId().toString())
                        .param("fechaReserva", LocalDate.now().plusDays(2).toString())
                        .param("horaReserva", "19:00")
                        .param("numeroPersonas", "6"))
                .andExpect(status().isOk())
                .andExpect(view().name("reservas/formulario"))
                .andExpect(model().attributeHasFieldErrors("reservaForm", "numeroPersonas"));

        // 9c. Intentar pagar un pedido que aun esta en estado RECIBIDO (sin haber sido entregado)
        mockMvc.perform(post("/pedidos/guardar")
                        .with(user("mesero1").roles("MESERO"))
                        .with(csrf())
                        .param("tipo", "MESA")
                        .param("mesaId", mesaPeque.getId().toString())
                        .param("items[0].platoId", platoLimonada.getId().toString())
                        .param("items[0].cantidad", "1"))
                .andExpect(status().is3xxRedirection());

        Pedido recienCreado = pedidoRepository.findAll().get(0);
        mockMvc.perform(post("/pagos/registrar")
                        .with(user("mesero1").roles("MESERO"))
                        .with(csrf())
                        .param("pedidoId", recienCreado.getId().toString())
                        .param("metodoPago", "EFECTIVO")
                        .param("montoRecibido", "20000.00"))
                .andExpect(status().isOk())
                .andExpect(view().name("pagos/formulario"))
                .andExpect(content().string(containsString("ENTREGADO")));

        assertThat(pagoRepository.count()).isZero();
    }

    @Test
    @Order(10)
    @DisplayName("CP-10: Cancelación de pedido en etapa permitida revierte el inventario y libera la mesa")
    void cp10_cancelacionRevierteStockYLiberaMesa() throws Exception {
        mockMvc.perform(post("/pedidos/guardar")
                        .with(user("mesero1").roles("MESERO"))
                        .with(csrf())
                        .param("tipo", "MESA")
                        .param("mesaId", mesaPeque.getId().toString())
                        .param("items[0].platoId", platoStockBajo.getId().toString())
                        .param("items[0].cantidad", "2"))
                .andExpect(status().is3xxRedirection());

        Pedido pedido = pedidoRepository.findAll().get(0);
        assertThat(platoRepository.findById(platoStockBajo.getId()).orElseThrow().getStock()).isZero();
        assertThat(mesaRepository.findById(mesaPeque.getId()).orElseThrow().getEstado()).isEqualTo(EstadoMesa.OCUPADA);

        mockMvc.perform(post("/pedidos/" + pedido.getId() + "/cambiar-estado")
                        .with(user("mesero1").roles("MESERO"))
                        .with(csrf())
                        .param("nuevoEstado", "CANCELADO")
                        .param("comentario", "Cliente debió retirarse por urgencia"))
                .andExpect(status().is3xxRedirection());

        assertThat(pedidoRepository.findById(pedido.getId()).orElseThrow().getEstado()).isEqualTo(EstadoPedido.CANCELADO);
        assertThat(platoRepository.findById(platoStockBajo.getId()).orElseThrow().getStock()).isEqualTo(2);
        assertThat(mesaRepository.findById(mesaPeque.getId()).orElseThrow().getEstado()).isEqualTo(EstadoMesa.DISPONIBLE);
    }

    @Test
    @Order(11)
    @DisplayName("CP-11: Landing page pública accesible sin sesión y conectada con la carta gastronómica")
    void cp11_landingPublicaYCarta() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(view().name("home/index"))
                .andExpect(content().string(containsString("Sabores del Pacífico")))
                .andExpect(content().string(containsString("Encocado de Pargo Rojo")))
                .andExpect(content().string(containsString("/menu")));

        mockMvc.perform(get("/menu"))
                .andExpect(status().isOk())
                .andExpect(view().name("platos/carta"))
                .andExpect(content().string(containsString("Limonada de Coco")));
    }

    @Test
    @Order(12)
    @DisplayName("CP-12: Exportación de reportes consolidados en formato CSV protegida por rol ADMIN")
    void cp12_exportacionReportesCsv() throws Exception {
        // Crear, entregar y pagar un pedido para verificar datos reales en los CSV
        mockMvc.perform(post("/pedidos/guardar")
                        .with(user("mesero1").roles("MESERO"))
                        .with(csrf())
                        .param("tipo", "MESA")
                        .param("mesaId", mesaPeque.getId().toString())
                        .param("items[0].platoId", platoEncocado.getId().toString())
                        .param("items[0].cantidad", "1"))
                .andExpect(status().is3xxRedirection());

        Pedido pedido = pedidoRepository.findAll().get(0);
        mockMvc.perform(post("/pedidos/" + pedido.getId() + "/cambiar-estado")
                        .with(user("cocina1").roles("COCINA")).with(csrf())
                        .param("nuevoEstado", "EN_PREPARACION"))
                .andExpect(status().is3xxRedirection());
        mockMvc.perform(post("/pedidos/" + pedido.getId() + "/cambiar-estado")
                        .with(user("cocina1").roles("COCINA")).with(csrf())
                        .param("nuevoEstado", "LISTO"))
                .andExpect(status().is3xxRedirection());
        mockMvc.perform(post("/pedidos/" + pedido.getId() + "/cambiar-estado")
                        .with(user("mesero1").roles("MESERO")).with(csrf())
                        .param("nuevoEstado", "ENTREGADO"))
                .andExpect(status().is3xxRedirection());
        mockMvc.perform(post("/pagos/registrar")
                        .with(user("mesero1").roles("MESERO")).with(csrf())
                        .param("pedidoId", pedido.getId().toString())
                        .param("metodoPago", "TARJETA")
                        .param("montoRecibido", "42000.00"))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(get("/reportes/exportar/ventas.csv").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", containsString("ventas_diarias_")))
                .andExpect(content().string(containsString("42000.00")));

        mockMvc.perform(get("/reportes/exportar/platos.csv").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", containsString("platos_mas_vendidos_")))
                .andExpect(content().string(containsString("Encocado de Pargo Rojo")));

        mockMvc.perform(get("/reportes/exportar/ventas.csv").with(user("mesero1").roles("MESERO")))
                .andExpect(status().isForbidden());
    }

    private Usuario crearUsuario(String username, String rawPass, String nombre, String email, RolUsuario rol, boolean activo) {
        Usuario u = new Usuario();
        u.setUsername(username);
        u.setPasswordHash(passwordEncoder.encode(rawPass));
        u.setNombreCompleto(nombre);
        u.setEmail(email);
        u.setRol(rol);
        u.setActivo(activo);
        return usuarioRepository.save(u);
    }

    private Plato crearPlato(Categoria cat, String codigo, String nombre, BigDecimal precio, int stock) {
        Plato p = new Plato();
        p.setCategoria(cat);
        p.setCodigo(codigo);
        p.setNombre(nombre);
        p.setDescripcion("Especialidad de la casa");
        p.setPrecio(precio);
        p.setStock(stock);
        p.setStockMinimo(5);
        p.setTiempoPreparacionMin(15);
        p.setDisponible(true);
        return platoRepository.save(p);
    }

    private Mesa crearMesa(String codigo, int capacidad, String ubicacion, EstadoMesa estado) {
        Mesa m = new Mesa();
        m.setCodigo(codigo);
        m.setCapacidad(capacidad);
        m.setUbicacion(ubicacion);
        m.setEstado(estado);
        m.setActiva(true);
        return mesaRepository.save(m);
    }
}
