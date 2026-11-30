package com.ecomarket.backend;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

/** Verifica que la aplicación arranca. No ejecuta el DataInitializer para no tocar los datos. */
@SpringBootTest(properties = "ecomarket.inicializar-datos=false")
class BackendApplicationTests {

	@Test
	void contextLoads() {
	}

}
