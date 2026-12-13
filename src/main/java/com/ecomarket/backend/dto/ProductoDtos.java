package com.ecomarket.backend.dto;

import java.math.BigDecimal;

import com.ecomarket.backend.model.Categoria;
import com.ecomarket.backend.model.Producto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** DTOs de productos. */
public final class ProductoDtos {

    private ProductoDtos() {
    }

    @Schema(description = "Datos para crear o actualizar un producto")
    public record ProductoRequest(
            @Schema(example = "miel-organica-500g")
            @NotBlank(message = "El slug es obligatorio")
            @Pattern(regexp = Patrones.SLUG, message = Patrones.SLUG_MENSAJE)
            String slug,

            @Schema(example = "ECO-MIEL-500")
            @NotBlank(message = "El código del producto es obligatorio")
            @Size(min = 3, message = "El código del producto debe tener al menos 3 caracteres")
            String codigo,

            @Schema(example = "Miel orgánica 500g")
            @NotBlank(message = "El nombre es obligatorio")
            @Size(max = 100, message = "El nombre admite máximo 100 caracteres")
            String nombre,

            @Schema(example = "Miel pura de abejas de la zona central.")
            @Size(max = 500, message = "La descripción admite máximo 500 caracteres")
            String descripcion,

            @Schema(example = "7990")
            @NotNull(message = "El precio es obligatorio")
            @DecimalMin(value = "0.00", message = "El precio no puede ser negativo")
            @Digits(integer = 10, fraction = 2, message = "El precio admite hasta 2 decimales")
            BigDecimal precio,

            @Schema(example = "50")
            @NotNull(message = "El stock es obligatorio")
            @Min(value = 0, message = "El stock no puede ser negativo")
            Integer stock,

            @Schema(example = "5", description = "Umbral de alerta de stock; opcional")
            @Min(value = 0, message = "El stock crítico no puede ser negativo")
            Integer stockCritico,

            @Schema(example = "/image/Miel orgánica 500g-1.png")
            String imagen,

            @Schema(example = "Frasco de miel orgánica")
            String alt,

            @Schema(description = "Id (ObjectId) de la categoría")
            @NotBlank(message = "La categoría es obligatoria")
            String categoriaId) {
    }

    @Schema(description = "Producto con los datos de su categoría")
    public record ProductoResponse(
            String id,
            String slug,
            String codigo,
            String nombre,
            String descripcion,
            BigDecimal precio,
            Integer stock,
            Integer stockCritico,
            String imagen,
            String alt,
            String categoriaId,
            @Schema(example = "alimentos-organicos") String categoriaSlug,
            @Schema(example = "Alimentos Orgánicos") String categoriaNombre) {

        /** @param categoria puede ser null si la categoría ya no existe. */
        public static ProductoResponse de(Producto p, Categoria categoria) {
            return new ProductoResponse(p.getId(), p.getSlug(),
                    p.getCodigo() != null ? p.getCodigo() : p.getSlug(), p.getNombre(), p.getDescripcion(),
                    p.getPrecio(), p.getStock(), p.getStockCritico(), p.getImagen(), p.getAlt(), p.getCategoriaId(),
                    categoria != null ? categoria.getSlug() : null,
                    categoria != null ? categoria.getNombre() : null);
        }
    }
}
