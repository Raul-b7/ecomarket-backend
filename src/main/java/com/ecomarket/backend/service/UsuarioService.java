package com.ecomarket.backend.service;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.ecomarket.backend.dto.AuthDtos.RegistroRequest;
import com.ecomarket.backend.dto.UsuarioDtos.UsuarioActualizarRequest;
import com.ecomarket.backend.dto.UsuarioDtos.UsuarioRequest;
import com.ecomarket.backend.dto.UsuarioDtos.UsuarioResponse;
import com.ecomarket.backend.exception.ConflictoException;
import com.ecomarket.backend.exception.RecursoNoEncontradoException;
import com.ecomarket.backend.model.Rol;
import com.ecomarket.backend.model.Usuario;
import com.ecomarket.backend.repository.UsuarioRepository;

import lombok.RequiredArgsConstructor;

/** CRUD de usuarios. Las contraseñas se guardan siempre cifradas con BCrypt. */
@Service
@RequiredArgsConstructor
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public List<UsuarioResponse> listar() {
        return usuarioRepository.findAll().stream().map(UsuarioResponse::de).toList();
    }

    public UsuarioResponse obtener(String id) {
        return UsuarioResponse.de(buscar(id));
    }

    /** Crea un usuario con cualquier rol (uso del ADMIN). */
    public UsuarioResponse crear(UsuarioRequest request) {
        String email = request.email().trim();
        validarEmailDisponible(email);
        Usuario usuario = Usuario.builder()
                .nombre(request.nombre().trim())
                .apellidos(request.apellidos().trim())
                .run(request.run().trim().toUpperCase(Locale.ROOT))
                .fechaNacimiento(request.fechaNacimiento())
                .region(request.region())
                .comuna(request.comuna())
                .direccion(request.direccion().trim())
                .email(email)
                .password(passwordEncoder.encode(request.password()))
                .rol(request.rol())
                .activo(request.activo() == null || request.activo())
                .build();
        return UsuarioResponse.de(usuarioRepository.save(usuario));
    }

    /** Registro público: siempre crea un CLIENTE activo. */
    public UsuarioResponse registrarCliente(RegistroRequest request) {
        return crear(new UsuarioRequest(request.nombre(), request.apellidos(), request.run(),
                request.fechaNacimiento(), request.region(), request.comuna(), request.direccion(),
                request.email(), request.password(), Rol.CLIENTE, true));
    }

    /** Actualiza los datos. Si no viene password, se mantiene la actual. */
    public UsuarioResponse actualizar(String id, UsuarioActualizarRequest request) {
        Usuario usuario = buscar(id);
        String email = request.email().trim();
        usuarioRepository.findByEmail(email)
                .filter(otro -> !otro.getId().equals(id))
                .ifPresent(otro -> {
                    throw new ConflictoException("El email '" + email + "' ya está registrado");
                });
        usuario.setNombre(request.nombre().trim());
        usuario.setApellidos(request.apellidos().trim());
        usuario.setRun(request.run().trim().toUpperCase(Locale.ROOT));
        usuario.setFechaNacimiento(request.fechaNacimiento());
        usuario.setRegion(request.region());
        usuario.setComuna(request.comuna());
        usuario.setDireccion(request.direccion().trim());
        usuario.setEmail(email);
        usuario.setRol(request.rol());
        usuario.setActivo(request.activo());
        if (request.password() != null && !request.password().isBlank()) {
            usuario.setPassword(passwordEncoder.encode(request.password()));
        }
        return UsuarioResponse.de(usuarioRepository.save(usuario));
    }

    public void eliminar(String id) {
        usuarioRepository.delete(buscar(id));
    }

    /** Busca la entidad completa (la usan otros servicios, por ejemplo BoletaService). */
    public Usuario buscar(String id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario", id));
    }

    /** Usuarios por id, para mostrar datos del cliente en listas de boletas (los inexistentes se omiten). */
    public Map<String, Usuario> buscarPorIds(Collection<String> ids) {
        Map<String, Usuario> porId = new HashMap<>();
        usuarioRepository.findAllById(ids).forEach(usuario -> porId.put(usuario.getId(), usuario));
        return porId;
    }

    private void validarEmailDisponible(String email) {
        if (usuarioRepository.existsByEmail(email)) {
            throw new ConflictoException("El email '" + email + "' ya está registrado");
        }
    }
}
