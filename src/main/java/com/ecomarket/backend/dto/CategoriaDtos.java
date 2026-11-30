package com.ecomarket.backend.dto;

import com.ecomarket.backend.model.Categoria;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** DTOs de categorías. */
public final class CategoriaDtos {

    private CategoriaDtos() {
    }

    @Schema(description = "Datos para crear o actualizar una categoría")
    public record CategoriaRequest(
            @Schema(example = "Cuidado Personal")
            @NotBlank(message = "El nombre es obligatorio")
            @Size(max = 60, message = "El nombre admite máximo 60 caracteres")
            String nombre,

            @Schema(example = "cuidado-personal")
            @NotBlank(message = "El slug es obligatorio")
            @Pattern(regexp = Patrones.SLUG, message = Patrones.SLUG_MENSAJE)
            String slug) {
    }

    @Schema(description = "Categoría")
    public record CategoriaResponse(String id, String nombre, String slug) {

        public static CategoriaResponse de(Categoria categoria) {
            return new CategoriaResponse(categoria.getId(), categoria.getNombre(), categoria.getSlug());
        }
    }
}
