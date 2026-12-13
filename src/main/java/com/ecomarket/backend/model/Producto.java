package com.ecomarket.backend.model;

import java.math.BigDecimal;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Producto de la tienda. Se relaciona con su categoría guardando el id de ésta
 * (referencia manual, sin @DBRef).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "productos")
public class Producto {

    /** ObjectId generado por MongoDB. */
    @Id
    private String id;

    /** Identificador legible, por ejemplo "jabon-artesanal-de-avena". */
    @NotBlank(message = "El slug del producto es obligatorio")
    @Indexed(unique = true, sparse = true)
    private String slug;

    @NotBlank(message = "El código del producto es obligatorio")
    @Size(min = 3, message = "El código del producto debe tener al menos 3 caracteres")
    private String codigo;

    @NotBlank(message = "El nombre del producto es obligatorio")
    private String nombre;

    private String descripcion;

    @NotNull(message = "El precio es obligatorio")
    @Min(value = 0, message = "El precio no puede ser negativo")
    private BigDecimal precio;

    @NotNull(message = "El stock es obligatorio")
    @Min(value = 0, message = "El stock no puede ser negativo")
    private Integer stock;

    @Min(value = 0, message = "El stock crítico no puede ser negativo")
    private Integer stockCritico;

    private String imagen;

    private String alt;

    /** Referencia a {@link Categoria#getId()}. */
    @NotBlank(message = "La categoría es obligatoria")
    @Indexed
    private String categoriaId;
}
