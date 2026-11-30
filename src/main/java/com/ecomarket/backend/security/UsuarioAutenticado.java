package com.ecomarket.backend.security;

import com.ecomarket.backend.model.Rol;

/**
 * Datos del usuario que hizo la petición, obtenidos del token JWT.
 * Se recibe en los controladores con @AuthenticationPrincipal.
 */
public record UsuarioAutenticado(String id, String email, String nombre, Rol rol) {
}
