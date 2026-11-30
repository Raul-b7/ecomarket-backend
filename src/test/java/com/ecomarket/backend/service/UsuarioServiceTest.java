package com.ecomarket.backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.ecomarket.backend.dto.AuthDtos.RegistroRequest;
import com.ecomarket.backend.dto.UsuarioDtos.UsuarioActualizarRequest;
import com.ecomarket.backend.dto.UsuarioDtos.UsuarioRequest;
import com.ecomarket.backend.dto.UsuarioDtos.UsuarioResponse;
import com.ecomarket.backend.exception.ConflictoException;
import com.ecomarket.backend.model.Rol;
import com.ecomarket.backend.model.Usuario;
import com.ecomarket.backend.repository.UsuarioRepository;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {

    @Mock
    private UsuarioRepository usuarioRepository;
    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UsuarioService usuarioService;

    private void simularGuardado() {
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void crearGuardaLaContrasenaCifradaNuncaEnTextoPlano() {
        when(usuarioRepository.existsByEmail("ana@correo.cl")).thenReturn(false);
        when(passwordEncoder.encode("ClaveSegura1")).thenReturn("$2a$hash");
        simularGuardado();

        usuarioService.crear(new UsuarioRequest("Ana", "ana@correo.cl", "ClaveSegura1", Rol.VENDEDOR, null));

        ArgumentCaptor<Usuario> guardado = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).save(guardado.capture());
        assertThat(guardado.getValue().getPassword()).isEqualTo("$2a$hash");
        assertThat(guardado.getValue().getRol()).isEqualTo(Rol.VENDEDOR);
        assertThat(guardado.getValue().isActivo()).isTrue();
    }

    @Test
    void crearConEmailDuplicadoDaConflicto() {
        when(usuarioRepository.existsByEmail("ana@correo.cl")).thenReturn(true);

        assertThatThrownBy(() -> usuarioService
                .crear(new UsuarioRequest("Ana", "ana@correo.cl", "ClaveSegura1", Rol.CLIENTE, true)))
                .isInstanceOf(ConflictoException.class)
                .hasMessageContaining("ya está registrado");
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void registroPublicoSiempreCreaUnCliente() {
        when(usuarioRepository.existsByEmail("ana@correo.cl")).thenReturn(false);
        when(passwordEncoder.encode("ClaveSegura1")).thenReturn("$2a$hash");
        simularGuardado();

        UsuarioResponse registrado = usuarioService
                .registrarCliente(new RegistroRequest("Ana", "ana@correo.cl", "ClaveSegura1"));

        assertThat(registrado.rol()).isEqualTo(Rol.CLIENTE);
    }

    @Test
    void actualizarConEmailDeOtroUsuarioDaConflicto() {
        Usuario ana = Usuario.builder().id("u1").email("ana@correo.cl").build();
        Usuario beto = Usuario.builder().id("u2").email("beto@correo.cl").build();
        when(usuarioRepository.findById("u1")).thenReturn(Optional.of(ana));
        when(usuarioRepository.findByEmail("beto@correo.cl")).thenReturn(Optional.of(beto));

        assertThatThrownBy(() -> usuarioService.actualizar("u1",
                new UsuarioActualizarRequest("Ana", "beto@correo.cl", null, Rol.CLIENTE, true)))
                .isInstanceOf(ConflictoException.class);
    }

    @Test
    void actualizarSinContrasenaMantieneLaActual() {
        Usuario ana = Usuario.builder().id("u1").nombre("Ana").email("ana@correo.cl").password("$2a$original")
                .rol(Rol.CLIENTE).build();
        when(usuarioRepository.findById("u1")).thenReturn(Optional.of(ana));
        when(usuarioRepository.findByEmail("ana@correo.cl")).thenReturn(Optional.of(ana));
        simularGuardado();

        UsuarioResponse actualizado = usuarioService.actualizar("u1",
                new UsuarioActualizarRequest("Ana María", "ana@correo.cl", null, Rol.VENDEDOR, true));

        assertThat(ana.getPassword()).isEqualTo("$2a$original");
        assertThat(actualizado.nombre()).isEqualTo("Ana María");
        assertThat(actualizado.rol()).isEqualTo(Rol.VENDEDOR);
        verify(passwordEncoder, never()).encode(any());
    }
}
