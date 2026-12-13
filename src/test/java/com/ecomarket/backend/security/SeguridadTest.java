package com.ecomarket.backend.security;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.ecomarket.backend.controller.BoletaController;
import com.ecomarket.backend.controller.AuthController;
import com.ecomarket.backend.controller.ProductoController;
import com.ecomarket.backend.controller.UsuarioController;
import com.ecomarket.backend.dto.AuthDtos.LoginResponse;
import com.ecomarket.backend.dto.BoletaDtos.BoletaRequest;
import com.ecomarket.backend.dto.BoletaDtos.BoletaResponse;
import com.ecomarket.backend.model.EstadoBoleta;
import com.ecomarket.backend.model.Rol;
import com.ecomarket.backend.model.Usuario;
import com.ecomarket.backend.repository.UsuarioRepository;
import com.ecomarket.backend.service.BoletaService;
import com.ecomarket.backend.service.AuthService;
import com.ecomarket.backend.service.ProductoService;
import com.ecomarket.backend.service.UsuarioService;

/**
 * Prueba las reglas de acceso por rol con peticiones HTTP simuladas (MockMvc) y tokens
 * JWT reales firmados con una clave de prueba. Los servicios están simulados.
 */
@WebMvcTest(controllers = { AuthController.class, UsuarioController.class, ProductoController.class,
        BoletaController.class },
        properties = "jwt.secret=" + SeguridadTest.SECRETO)
@Import({ SecurityConfig.class, JwtService.class })
class SeguridadTest {

    static final String SECRETO = "clave-de-prueba-solo-para-tests-1234567890";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UsuarioRepository usuarioRepository;
    @MockitoBean
    private UsuarioService usuarioService;
    @MockitoBean
    private AuthService authService;
    @MockitoBean
    private ProductoService productoService;
    @MockitoBean
    private BoletaService boletaService;

    private final JwtService jwtService = new JwtService(SECRETO, 120);

    private final Usuario admin = usuario("id-admin", Rol.ADMIN);
    private final Usuario vendedor = usuario("id-vendedor", Rol.VENDEDOR);
    private final Usuario cliente = usuario("id-cliente", Rol.CLIENTE);

    private static Usuario usuario(String id, Rol rol) {
        return Usuario.builder().id(id).nombre(rol.name()).email(id + "@correo.cl").password("x").rol(rol)
                .activo(true).build();
    }

    @BeforeEach
    void preparar() {
        for (Usuario u : List.of(admin, vendedor, cliente)) {
            when(usuarioRepository.findById(u.getId())).thenReturn(Optional.of(u));
        }
    }

    private String bearer(Usuario usuario) {
        return "Bearer " + jwtService.generarToken(usuario);
    }

    @Test
    void sinTokenResponde401ConMensajeJson() throws Exception {
        mockMvc.perform(get("/api/v1/usuarios"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.mensaje").exists());
    }

    @Test
    void tokenFalsificadoResponde401() throws Exception {
        String tokenAjeno = new JwtService("otra-clave-distinta-de-al-menos-32-caracteres", 120).generarToken(admin);

        mockMvc.perform(get("/api/v1/usuarios").header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenAjeno))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void renovarConTokenValidoDevuelveUnTokenNuevo() throws Exception {
        when(authService.renovar("id-admin"))
                .thenReturn(new LoginResponse("token-renovado", "ADMIN", null, "id-admin@correo.cl", Rol.ADMIN, null));

        mockMvc.perform(post("/api/v1/auth/refresh").header(HttpHeaders.AUTHORIZATION, bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("token-renovado"))
                .andExpect(jsonPath("$.rol").value("ADMIN"));

        verify(authService).renovar("id-admin");
    }

    @Test
    void renovarSinTokenOVencidoResponde401() throws Exception {
        String vencido = "Bearer " + new JwtService(SECRETO, -1).generarToken(admin);

        mockMvc.perform(post("/api/v1/auth/refresh")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/v1/auth/refresh").header(HttpHeaders.AUTHORIZATION, vencido))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void usuarioDesactivadoPierdeElAccesoAunqueSuTokenSeaValido() throws Exception {
        String token = bearer(admin);
        admin.setActivo(false);

        mockMvc.perform(get("/api/v1/usuarios").header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void vendedorNoPuedeCrearProductos() throws Exception {
        mockMvc.perform(post("/api/v1/productos").header(HttpHeaders.AUTHORIZATION, bearer(vendedor))
                .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void vendedorNoPuedeVerUsuarios() throws Exception {
        mockMvc.perform(get("/api/v1/usuarios").header(HttpHeaders.AUTHORIZATION, bearer(vendedor)))
                .andExpect(status().isForbidden());
    }

    @Test
    void vendedorPuedeVerLaListaDeBoletas() throws Exception {
        when(boletaService.listar()).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/boletas").header(HttpHeaders.AUTHORIZATION, bearer(vendedor)))
                .andExpect(status().isOk());
    }

    @Test
    void clienteNoPuedeVerTodasLasBoletas() throws Exception {
        mockMvc.perform(get("/api/v1/boletas").header(HttpHeaders.AUTHORIZATION, bearer(cliente)))
                .andExpect(status().isForbidden());
    }

    @Test
    void clienteCompraComoElUsuarioDelToken() throws Exception {
        when(boletaService.crear(eq("id-cliente"), any(BoletaRequest.class))).thenReturn(new BoletaResponse("b1", 1L,
                Instant.now(), "id-cliente", "CLIENTE", "id-cliente@correo.cl", "Av. Central 123",
                new BigDecimal("3490.00"),
                new BigDecimal("0.00"), null, new BigDecimal("2990.00"), new BigDecimal("6480.00"),
                EstadoBoleta.PAGADA, List.of()));

        mockMvc.perform(post("/api/v1/boletas").header(HttpHeaders.AUTHORIZATION, bearer(cliente))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"items\":[{\"productoId\":\"p1\",\"cantidad\":1}]}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.numero").value(1));

        verify(boletaService).crear(eq("id-cliente"), any(BoletaRequest.class));
    }

    @Test
    void adminPuedeVerUsuarios() throws Exception {
        when(usuarioService.listar()).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/usuarios").header(HttpHeaders.AUTHORIZATION, bearer(admin)))
                .andExpect(status().isOk());
    }

    @Test
    void catalogoEsPublico() throws Exception {
        when(productoService.listar(null)).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/productos")).andExpect(status().isOk());
    }
}
