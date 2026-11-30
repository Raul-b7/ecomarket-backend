package com.ecomarket.backend.model;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Compra de un usuario. Las líneas de la compra ({@link DetalleBoleta}) van embebidas
 * dentro del mismo documento, así la boleta completa se guarda en una sola operación.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "boletas")
public class Boleta {

    @Id
    private String id;

    /** Número correlativo visible para el cliente (1, 2, 3...). */
    @NotNull
    @Indexed(unique = true)
    private Long numero;

    @NotNull
    private Instant fecha;

    /** Referencia a {@link Usuario#getId()}. */
    @NotBlank(message = "El usuario es obligatorio")
    @Indexed
    private String usuarioId;

    @NotNull
    @Min(0)
    private Integer subtotal;

    @NotNull
    @Min(0)
    private Integer descuento;

    /** Código del cupón aplicado (por ejemplo "ECO10"), o null si no se usó. */
    private String cupon;

    @NotNull
    @Min(0)
    private Integer envio;

    @NotNull
    @Min(0)
    private Integer total;

    @NotNull
    @Builder.Default
    private EstadoBoleta estado = EstadoBoleta.PAGADA;

    @Valid
    @NotEmpty(message = "La boleta debe tener al menos un producto")
    @Builder.Default
    private List<DetalleBoleta> detalles = new ArrayList<>();
}
