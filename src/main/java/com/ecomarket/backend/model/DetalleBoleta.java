package com.ecomarket.backend.model;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Línea de una boleta (va embebida dentro de {@link Boleta}, no tiene colección propia).
 * Guarda una "foto" del nombre y precio del producto al momento de la compra, para que
 * la boleta no cambie si después el producto cambia de precio.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DetalleBoleta {

    /** Referencia a {@link Producto#getId()}. */
    @NotBlank
    private String productoId;

    @NotBlank
    private String nombreProducto;

    @NotNull
    @DecimalMin(value = "0.00", message = "El precio unitario no puede ser negativo")
    private BigDecimal precioUnitario;

    @NotNull
    @Min(value = 1, message = "La cantidad mínima es 1")
    private Integer cantidad;

    @NotNull
    @DecimalMin(value = "0.00", message = "El subtotal no puede ser negativo")
    private BigDecimal subtotal;
}
