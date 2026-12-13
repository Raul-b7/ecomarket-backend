package com.ecomarket.backend.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.ecomarket.backend.dto.AuthDtos.LoginRequest;
import com.ecomarket.backend.dto.AuthDtos.LoginResponse;
import com.ecomarket.backend.dto.AuthDtos.RegistroRequest;
import com.ecomarket.backend.dto.UsuarioDtos.UsuarioResponse;
import com.ecomarket.backend.exception.CredencialesInvalidasException;
import com.ecomarket.backend.model.Usuario;
import com.ecomarket.backend.repository.UsuarioRepository;
import com.ecomarket.backend.security.JwtService;

import lombok.RequiredArgsConstructor;

/** Registro de clientes e inicio de sesión con JWT. */
@Service
@RequiredArgsConstructor
public class AuthService {

    static final String CREDENCIALES_INCORRECTAS = "Email o contraseña incorrectos";

    private final UsuarioService usuarioService;
    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public UsuarioResponse registrar(RegistroRequest request) {
        return usuarioService.registrarCliente(request);
    }

    /**
     * Verifica las credenciales y devuelve un token JWT. Usa el mismo mensaje si el email no
     * existe o si la contraseña es incorrecta, para no revelar qué emails están registrados.
     */
    public LoginResponse login(LoginRequest request) {
        Usuario usuario = usuarioRepository.findByEmail(request.email().trim())
                .filter(u -> passwordEncoder.matches(request.password(), u.getPassword()))
                .orElseThrow(() -> new CredencialesInvalidasException(CREDENCIALES_INCORRECTAS));
        if (!usuario.isActivo()) {
            throw new CredencialesInvalidasException("La cuenta está desactivada");
        }
        return new LoginResponse(jwtService.generarToken(usuario), usuario.getNombre(), usuario.getApellidos(),
                usuario.getEmail(), usuario.getRol(), usuario.getDireccion());
    }

    /** Renueva el token de un usuario autenticado, usando sus datos y rol actuales. */
    public LoginResponse renovar(String usuarioId) {
        Usuario usuario = usuarioRepository.findById(usuarioId)
                .filter(Usuario::isActivo)
                .orElseThrow(() -> new CredencialesInvalidasException("La sesión ya no es válida"));
        return new LoginResponse(jwtService.generarToken(usuario), usuario.getNombre(), usuario.getApellidos(),
                usuario.getEmail(), usuario.getRol(), usuario.getDireccion());
    }
}
