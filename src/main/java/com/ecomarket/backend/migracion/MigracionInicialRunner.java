package com.ecomarket.backend.migracion;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;

/**
 * Ejecuta la migración al arrancar, SOLO con el perfil "migracion":
 * mvnw spring-boot:run -Dspring-boot.run.profiles=migracion
 */
@Component
@Profile("migracion")
@RequiredArgsConstructor
public class MigracionInicialRunner implements CommandLineRunner {

    private final MigracionInicialService migracionInicialService;

    @Override
    public void run(String... args) {
        migracionInicialService.ejecutar();
    }
}
