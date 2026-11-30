package com.ecomarket.backend.dto;

import com.ecomarket.backend.model.Rol;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** DTOs de autenticación. */
public final class AuthDtos {

    private AuthDtos() {
    }

    @Schema(description = "Registro de un nuevo cliente")
    public record RegistroRequest(
            @Schema(example = "Ana Pérez")
            @NotBlank(message = "El nombre es obligatorio")
            @Size(max = 80, message = "El nombre admite máximo 80 caracteres")
            String nombre,

            @Schema(example = "ana@correo.cl")
            @NotBlank(message = "El email es obligatorio")
            @Email(message = "El email no es válido")
            String email,

            @Schema(example = "ClaveSegura1")
            @NotBlank(message = "La contraseña es obligatoria")
            @Size(min = 8, max = 72, message = "La contraseña debe tener entre 8 y 72 caracteres")
            String password) {
    }

    @Schema(description = "Credenciales de inicio de sesión")
    public record LoginRequest(
            @Schema(example = "ana@correo.cl")
            @NotBlank(message = "El email es obligatorio")
            @Email(message = "El email no es válido")
            String email,

            @Schema(example = "ClaveSegura1")
            @NotBlank(message = "La contraseña es obligatoria")
            String password) {
    }

    @Schema(description = "Sesión iniciada")
    public record LoginResponse(String token, String nombre, String email, Rol rol) {
    }
}
