package com.ecomarket.backend.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Línea de una boleta. Guarda una "foto" del nombre y precio del producto al momento
 * de la compra, para que la boleta no cambie si después el producto cambia de precio.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "detalles_boleta")
public class DetalleBoleta {

    @Id
    private String id;

    /** Referencia a {@link Boleta#getId()}. */
    @NotBlank
    @Indexed
    private String boletaId;

    /** Referencia a {@link Producto#getId()}. */
    @NotBlank
    private String productoId;

    @NotBlank
    private String nombreProducto;

    @NotNull
    @Min(value = 0, message = "El precio unitario no puede ser negativo")
    private Integer precioUnitario;

    @NotNull
    @Min(value = 1, message = "La cantidad mínima es 1")
    private Integer cantidad;

    @NotNull
    @Min(value = 0, message = "El subtotal no puede ser negativo")
    private Integer subtotal;
}
