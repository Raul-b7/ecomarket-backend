package com.ecomarket.backend;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Verifica que la aplicación arranca. No ejecuta el DataInitializer para no tocar los datos
 * y usa una clave JWT de prueba (no depende del .env).
 */
@SpringBootTest(properties = {
		"ecomarket.inicializar-datos=false",
		"jwt.secret=clave-de-prueba-solo-para-tests-1234567890" })
class BackendApplicationTests {

	@Test
	void contextLoads() {
	}

}
