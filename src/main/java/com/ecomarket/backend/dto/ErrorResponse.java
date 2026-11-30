package com.ecomarket.backend.dto;

import java.time.Instant;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonInclude;

import io.swagger.v3.oas.annotations.media.Schema;

/** Formato único de todas las respuestas de error de la API. */
@Schema(description = "Respuesta de error")
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErrorResponse(
        @Schema(example = "2026-11-30T18:00:00Z") Instant timestamp,
        @Schema(example = "409") int status,
        @Schema(example = "Conflict") String error,
        @Schema(example = "Stock insuficiente para 'Miel orgánica 500g': disponible 2, solicitado 5") String mensaje,
        @Schema(example = "/api/v1/boletas") String ruta,
        @Schema(description = "Errores por campo (solo en errores de validación)") Map<String, String> errores) {
}
