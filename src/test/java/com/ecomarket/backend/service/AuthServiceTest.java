package com.ecomarket.backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.ecomarket.backend.dto.AuthDtos.LoginRequest;
import com.ecomarket.backend.dto.AuthDtos.LoginResponse;
import com.ecomarket.backend.exception.CredencialesInvalidasException;
import com.ecomarket.backend.model.Rol;
import com.ecomarket.backend.model.Usuario;
import com.ecomarket.backend.repository.UsuarioRepository;
import com.ecomarket.backend.security.JwtService;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UsuarioService usuarioService;
    @Mock
    private UsuarioRepository usuarioRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthService authService;

    private final Usuario vendedor = Usuario.builder().id("u1").nombre("Vendedor").email("v@correo.cl")
            .password("$2a$hash").rol(Rol.VENDEDOR).activo(true).build();

    @Test
    void loginCorrectoDevuelveTokenYDatosDelUsuario() {
        when(usuarioRepository.findByEmail("v@correo.cl")).thenReturn(Optional.of(vendedor));
        when(passwordEncoder.matches("ClaveSegura1", "$2a$hash")).thenReturn(true);
        when(jwtService.generarToken(vendedor)).thenReturn("token-jwt");

        LoginResponse sesion = authService.login(new LoginRequest("v@correo.cl", "ClaveSegura1"));

        assertThat(sesion.token()).isEqualTo("token-jwt");
        assertThat(sesion.rol()).isEqualTo(Rol.VENDEDOR);
        assertThat(sesion.nombre()).isEqualTo("Vendedor");
    }

    @Test
    void contrasenaIncorrectaYEmailInexistenteDanElMismoError() {
        when(usuarioRepository.findByEmail("v@correo.cl")).thenReturn(Optional.of(vendedor));
        when(passwordEncoder.matches("mala", "$2a$hash")).thenReturn(false);
        when(usuarioRepository.findByEmail("nadie@correo.cl")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(new LoginRequest("v@correo.cl", "mala")))
                .isInstanceOf(CredencialesInvalidasException.class)
                .hasMessage(AuthService.CREDENCIALES_INCORRECTAS);
        assertThatThrownBy(() -> authService.login(new LoginRequest("nadie@correo.cl", "mala")))
                .isInstanceOf(CredencialesInvalidasException.class)
                .hasMessage(AuthService.CREDENCIALES_INCORRECTAS);
    }

    @Test
    void cuentaDesactivadaNoPuedeIniciarSesion() {
        vendedor.setActivo(false);
        when(usuarioRepository.findByEmail("v@correo.cl")).thenReturn(Optional.of(vendedor));
        when(passwordEncoder.matches("ClaveSegura1", "$2a$hash")).thenReturn(true);

        assertThatThrownBy(() -> authService.login(new LoginRequest("v@correo.cl", "ClaveSegura1")))
                .isInstanceOf(CredencialesInvalidasException.class)
                .hasMessageContaining("desactivada");
    }
}
