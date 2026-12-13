package com.ecomarket.backend.model;

import java.time.LocalDate;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Usuario del sistema con su rol. Esta clase nunca se devuelve directamente en la API:
 * las respuestas usan DTOs sin el password.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "usuarios")
public class Usuario {

    @Id
    private String id;

    @NotBlank(message = "El nombre es obligatorio")
    @Size(max = 50, message = "El nombre admite máximo 50 caracteres")
    private String nombre;

    @NotBlank(message = "Los apellidos son obligatorios")
    @Size(max = 100, message = "Los apellidos admiten máximo 100 caracteres")
    private String apellidos;

    @NotBlank(message = "El RUN es obligatorio")
    @RunValido
    private String run;

    private LocalDate fechaNacimiento;

    @NotBlank(message = "La región es obligatoria")
    private String region;

    @NotBlank(message = "La comuna es obligatoria")
    private String comuna;

    @NotBlank(message = "La dirección es obligatoria")
    @Size(max = 300, message = "La dirección admite máximo 300 caracteres")
    private String direccion;

    @NotBlank(message = "El email es obligatorio")
    @Email(message = "El email no es válido")
    @Indexed(unique = true)
    private String email;

    /** Hash BCrypt de la contraseña (nunca la contraseña en texto plano). */
    @NotBlank(message = "La contraseña es obligatoria")
    private String password;

    @NotNull(message = "El rol es obligatorio")
    private Rol rol;

    @Builder.Default
    private boolean activo = true;
}
