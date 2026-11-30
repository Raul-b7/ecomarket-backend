package com.ecomarket.backend.controller;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;

import lombok.RequiredArgsConstructor;

@Tag(name = "Estado", description = "Verificación de que la API y la base de datos responden")
@SecurityRequirements
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class HealthController {

    private final MongoTemplate mongoTemplate;

    @Operation(summary = "Estado de la API", description = "Indica si la API funciona y cuántos productos hay en la base de datos.")
    @ApiResponse(responseCode = "200", description = "API funcionando")
    @GetMapping("/health")
    public Map<String, Object> health() {
        Map<String, Object> respuesta = new LinkedHashMap<>();
        respuesta.put("mensaje", "API EcoMarket funcionando");
        respuesta.put("productosEnBD", mongoTemplate.getCollection("productos").countDocuments());
        return respuesta;
    }
}
