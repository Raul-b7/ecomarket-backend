package com.ecomarket.backend.model;

import java.time.Instant;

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

/** Encabezado de una compra. Sus líneas están en {@link DetalleBoleta}. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "boletas")
public class Boleta {

    @Id
    private String id;

    /** Referencia a {@link Usuario#getId()}. */
    @NotBlank(message = "El usuario es obligatorio")
    @Indexed
    private String usuarioId;

    @NotNull
    private Instant fecha;

    @NotNull
    @Min(value = 0, message = "El total no puede ser negativo")
    private Integer total;

    @NotNull
    @Builder.Default
    private EstadoBoleta estado = EstadoBoleta.PAGADA;
}
