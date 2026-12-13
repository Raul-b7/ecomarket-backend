package com.ecomarket.backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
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

    private static final String RUN_VALIDO = "190110222";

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
        when(usuarioRepository.existsByEmail("ana@gmail.com")).thenReturn(false);
        when(passwordEncoder.encode("Clave1")).thenReturn("$2a$hash");
        simularGuardado();

        usuarioService.crear(usuarioRequest("ana@gmail.com", "Clave1", Rol.VENDEDOR, null));

        ArgumentCaptor<Usuario> guardado = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).save(guardado.capture());
        assertThat(guardado.getValue().getPassword()).isEqualTo("$2a$hash");
        assertThat(guardado.getValue().getRun()).isEqualTo(RUN_VALIDO);
        assertThat(guardado.getValue().getApellidos()).isEqualTo("Pérez");
        assertThat(guardado.getValue().getDireccion()).isEqualTo("Av. Central 123");
        assertThat(guardado.getValue().getRol()).isEqualTo(Rol.VENDEDOR);
        assertThat(guardado.getValue().isActivo()).isTrue();
    }

    @Test
    void crearConEmailDuplicadoDaConflicto() {
        when(usuarioRepository.existsByEmail("ana@gmail.com")).thenReturn(true);

        assertThatThrownBy(() -> usuarioService
                .crear(usuarioRequest("ana@gmail.com", "Clave1", Rol.CLIENTE, true)))
                .isInstanceOf(ConflictoException.class)
                .hasMessageContaining("ya está registrado");
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void registroPublicoSiempreCreaUnCliente() {
        when(usuarioRepository.existsByEmail("ana@gmail.com")).thenReturn(false);
        when(passwordEncoder.encode("Clave1")).thenReturn("$2a$hash");
        simularGuardado();

        UsuarioResponse registrado = usuarioService
                .registrarCliente(new RegistroRequest("Ana", "Pérez", RUN_VALIDO, null,
                        "Región Metropolitana de Santiago", "Santiago", "Av. Central 123",
                        "ana@gmail.com", "Clave1"));

        assertThat(registrado.rol()).isEqualTo(Rol.CLIENTE);
        assertThat(registrado.run()).isEqualTo(RUN_VALIDO);
        assertThat(registrado.region()).isEqualTo("Región Metropolitana de Santiago");
    }

    @Test
    void actualizarConEmailDeOtroUsuarioDaConflicto() {
        Usuario ana = Usuario.builder().id("u1").email("ana@gmail.com").build();
        Usuario beto = Usuario.builder().id("u2").email("beto@duoc.cl").build();
        when(usuarioRepository.findById("u1")).thenReturn(Optional.of(ana));
        when(usuarioRepository.findByEmail("beto@duoc.cl")).thenReturn(Optional.of(beto));

        assertThatThrownBy(() -> usuarioService.actualizar("u1",
                usuarioActualizarRequest("Ana", "Pérez", "beto@duoc.cl", null, Rol.CLIENTE)))
                .isInstanceOf(ConflictoException.class);
    }

    @Test
    void actualizarSinContrasenaMantieneLaActual() {
        Usuario ana = Usuario.builder().id("u1").nombre("Ana").apellidos("Pérez").run(RUN_VALIDO)
                .email("ana@gmail.com").password("$2a$original").rol(Rol.CLIENTE).build();
        when(usuarioRepository.findById("u1")).thenReturn(Optional.of(ana));
        when(usuarioRepository.findByEmail("ana@gmail.com")).thenReturn(Optional.of(ana));
        simularGuardado();

        UsuarioResponse actualizado = usuarioService.actualizar("u1",
                usuarioActualizarRequest("Ana María", "Pérez Soto", "ana@gmail.com", null, Rol.VENDEDOR));

        assertThat(ana.getPassword()).isEqualTo("$2a$original");
        assertThat(actualizado.nombre()).isEqualTo("Ana María");
        assertThat(actualizado.apellidos()).isEqualTo("Pérez Soto");
        assertThat(actualizado.rol()).isEqualTo(Rol.VENDEDOR);
        verify(passwordEncoder, never()).encode(any());
    }

    private UsuarioRequest usuarioRequest(String email, String password, Rol rol, Boolean activo) {
        return new UsuarioRequest("Ana", "Pérez", RUN_VALIDO, LocalDate.of(1995, 5, 21),
                "Región Metropolitana de Santiago", "Santiago", "Av. Central 123",
                email, password, rol, activo);
    }

    private UsuarioActualizarRequest usuarioActualizarRequest(
            String nombre, String apellidos, String email, String password, Rol rol) {
        return new UsuarioActualizarRequest(nombre, apellidos, RUN_VALIDO, null,
                "Región Metropolitana de Santiago", "Santiago", "Av. Central 123",
                email, password, rol, true);
    }
}
