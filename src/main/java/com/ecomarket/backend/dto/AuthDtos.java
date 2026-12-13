package com.ecomarket.backend.dto;

import java.time.LocalDate;

import com.ecomarket.backend.model.Rol;
import com.ecomarket.backend.model.RunValido;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** DTOs de autenticación. */
public final class AuthDtos {

    private AuthDtos() {
    }

    @Schema(description = "Registro de un nuevo cliente")
    public record RegistroRequest(
            @Schema(example = "Ana Pérez")
            @NotBlank(message = "El nombre es obligatorio")
            @Size(max = 50, message = "El nombre admite máximo 50 caracteres")
            String nombre,

            @NotBlank(message = "Los apellidos son obligatorios")
            @Size(max = 100, message = "Los apellidos admiten máximo 100 caracteres")
            String apellidos,

            @Schema(example = "190110222")
            @NotBlank(message = "El RUN es obligatorio")
            @RunValido
            String run,

            @Schema(example = "1995-05-21")
            LocalDate fechaNacimiento,

            @NotBlank(message = "La región es obligatoria")
            String region,

            @NotBlank(message = "La comuna es obligatoria")
            String comuna,

            @NotBlank(message = "La dirección es obligatoria")
            @Size(max = 300, message = "La dirección admite máximo 300 caracteres")
            String direccion,

            @Schema(example = "ana@gmail.com")
            @NotBlank(message = "El email es obligatorio")
            @Email(message = "El email no es válido")
            @Size(max = 100, message = "El email admite máximo 100 caracteres")
            @Pattern(regexp = "(?i)^[^\\s@]+@(duoc\\.cl|profesor\\.duoc\\.cl|gmail\\.com)$",
                    message = "El email debe terminar en @duoc.cl, @profesor.duoc.cl o @gmail.com")
            String email,

            @Schema(example = "Clave123")
            @NotBlank(message = "La contraseña es obligatoria")
            @Size(min = 4, max = 10, message = "La contraseña debe tener entre 4 y 10 caracteres")
            String password) {
    }

    @Schema(description = "Credenciales de inicio de sesión")
    public record LoginRequest(
            @Schema(example = "ana@gmail.com")
            @NotBlank(message = "El email es obligatorio")
            @Email(message = "El email no es válido")
            @Size(max = 100, message = "El email admite máximo 100 caracteres")
            @Pattern(regexp = "(?i)^[^\\s@]+@(duoc\\.cl|profesor\\.duoc\\.cl|gmail\\.com)$",
                    message = "El email debe terminar en @duoc.cl, @profesor.duoc.cl o @gmail.com")
            String email,

            @Schema(example = "Clave123")
            @NotBlank(message = "La contraseña es obligatoria")
            @Size(min = 4, max = 10, message = "La contraseña debe tener entre 4 y 10 caracteres")
            String password) {
    }

    @Schema(description = "Sesión iniciada")
    public record LoginResponse(String token, String nombre, String apellidos, String email, Rol rol, String direccion) {
    }
}
