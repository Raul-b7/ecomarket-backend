package com.ecomarket.backend.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;

/**
 * Datos generales de la documentación Swagger (/swagger-ui.html) y botón "Authorize"
 * para probar los endpoints protegidos con un token JWT.
 */
@Configuration
public class OpenApiConfig {

    public static final String ESQUEMA_JWT = "bearerAuth";

    @Bean
    public OpenAPI ecomarketOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("API EcoMarket")
                        .description("API REST de EcoMarket, tienda de productos sustentables. Permite gestionar "
                                + "productos, categorías, usuarios y compras (boletas). Para los endpoints protegidos: "
                                + "inicia sesión en POST /api/v1/auth/login, copia el token y pégalo en \"Authorize\". "
                                + "Proyecto de la asignatura DSY1104 Fullstack II, DuocUC.")
                        .version("1.0"))
                .components(new Components().addSecuritySchemes(ESQUEMA_JWT, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")
                        .description("Token obtenido en POST /api/v1/auth/login")))
                .addSecurityItem(new SecurityRequirement().addList(ESQUEMA_JWT));
    }
}
