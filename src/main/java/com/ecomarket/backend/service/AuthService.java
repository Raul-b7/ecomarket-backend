package com.ecomarket.backend.service;

import org.springframework.stereotype.Service;

import com.ecomarket.backend.dto.AuthDtos.LoginRequest;
import com.ecomarket.backend.dto.AuthDtos.LoginResponse;
import com.ecomarket.backend.dto.AuthDtos.RegistroRequest;
import com.ecomarket.backend.dto.UsuarioDtos.UsuarioResponse;

import lombok.RequiredArgsConstructor;

/** Registro y login. El login con JWT se completa en la FASE C. */
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UsuarioService usuarioService;

    public UsuarioResponse registrar(RegistroRequest request) {
        return usuarioService.registrarCliente(request);
    }

    public LoginResponse login(LoginRequest request) {
        throw new UnsupportedOperationException("El login con JWT se implementa en la FASE C");
    }
}
