package com.ecomarket.backend.dto;

import com.ecomarket.backend.model.Rol;
import com.ecomarket.backend.model.Usuario;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** DTOs de usuarios. Ninguna respuesta incluye el password. */
public final class UsuarioDtos {

    private UsuarioDtos() {
    }

    @Schema(description = "Datos para crear un usuario (solo ADMIN)")
    public record UsuarioRequest(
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
            String password,

            @Schema(example = "VENDEDOR")
            @NotNull(message = "El rol es obligatorio")
            Rol rol,

            @Schema(example = "true", description = "Si se omite, el usuario queda activo")
            Boolean activo) {
    }

    @Schema(description = "Datos para actualizar un usuario. Si password viene vacío, se mantiene la actual.")
    public record UsuarioActualizarRequest(
            @NotBlank(message = "El nombre es obligatorio")
            @Size(max = 80, message = "El nombre admite máximo 80 caracteres")
            String nombre,

            @NotBlank(message = "El email es obligatorio")
            @Email(message = "El email no es válido")
            String email,

            @Size(min = 8, max = 72, message = "La contraseña debe tener entre 8 y 72 caracteres")
            String password,

            @NotNull(message = "El rol es obligatorio")
            Rol rol,

            @NotNull(message = "Debe indicar si el usuario está activo")
            Boolean activo) {
    }

    @Schema(description = "Usuario (sin password)")
    public record UsuarioResponse(String id, String nombre, String email, Rol rol, boolean activo) {

        public static UsuarioResponse de(Usuario usuario) {
            return new UsuarioResponse(usuario.getId(), usuario.getNombre(), usuario.getEmail(), usuario.getRol(),
                    usuario.isActivo());
        }
    }
}
