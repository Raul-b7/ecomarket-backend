package com.ecomarket.backend.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;

/** Datos generales de la documentación Swagger (/swagger-ui.html). */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI ecomarketOpenApi() {
        return new OpenAPI().info(new Info()
                .title("API EcoMarket")
                .description("API REST de EcoMarket, tienda de productos sustentables. Permite gestionar productos, "
                        + "categorías, usuarios y compras (boletas). Proyecto de la asignatura DSY1104 Fullstack II, "
                        + "DuocUC.")
                .version("1.0"));
    }
}
