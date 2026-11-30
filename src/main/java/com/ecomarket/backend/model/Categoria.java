package com.ecomarket.backend.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Categoría de productos (por ejemplo, "Cuidado Personal"). */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "categorias")
public class Categoria {

    /** ObjectId generado por MongoDB. */
    @Id
    private String id;

    @NotBlank(message = "El nombre de la categoría es obligatorio")
    private String nombre;

    /** Identificador legible usado en las URLs del frontend, por ejemplo "cuidado-personal". */
    @NotBlank(message = "El slug de la categoría es obligatorio")
    @Indexed(unique = true, sparse = true)
    private String slug;
}
