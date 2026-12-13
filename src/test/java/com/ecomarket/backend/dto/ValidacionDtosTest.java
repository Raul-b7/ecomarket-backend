package com.ecomarket.backend.dto;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.ecomarket.backend.dto.AuthDtos.LoginRequest;
import com.ecomarket.backend.dto.AuthDtos.RegistroRequest;
import com.ecomarket.backend.dto.BoletaDtos.BoletaRequest;
import com.ecomarket.backend.dto.BoletaDtos.ItemCompraRequest;
import com.ecomarket.backend.dto.ProductoDtos.ProductoRequest;
import com.ecomarket.backend.dto.UsuarioDtos.UsuarioActualizarRequest;
import com.ecomarket.backend.dto.UsuarioDtos.UsuarioRequest;
import com.ecomarket.backend.model.Rol;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

class ValidacionDtosTest {

    private static final String RUN_VALIDO = "190110222";
    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void crearValidador() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void cerrarValidador() {
        factory.close();
    }

    @Test
    void aceptaDominiosPermitidosEnRegistroLoginYAdministracion() {
        assertThat(validator.validate(registro("ana@duoc.cl"))).isEmpty();
        assertThat(validator.validate(new LoginRequest("ana@profesor.duoc.cl", "1234567890"))).isEmpty();
        assertThat(validator.validate(usuario("ana@gmail.com"))).isEmpty();
        assertThat(validator.validate(usuarioActualizar("ana@duoc.cl"))).isEmpty();
    }

    @Test
    void rechazaDominiosNoPermitidosEnTodosLosDtosDeUsuario() {
        assertaEmailInvalido(validator.validate(registro("ana@hotmail.com")));
        assertaEmailInvalido(validator.validate(new LoginRequest("ana@hotmail.com", "1234")));
        assertaEmailInvalido(validator.validate(usuario("ana@hotmail.com")));
        assertaEmailInvalido(validator.validate(usuarioActualizar("ana@hotmail.com")));
    }

    @Test
    void validaLongitudMaximaDeCorreoYRangoDeContrasena() {
        String correoLargo = "a".repeat(91) + "@gmail.com";
        contieneCampo(validator.validate(new LoginRequest(correoLargo, "1234")), "email");

        contieneCampo(validator.validate(new LoginRequest("ana@gmail.com", "123")), "password");
        contieneCampo(validator.validate(new LoginRequest("ana@gmail.com", "12345678901")), "password");
    }

    @Test
    void validaLosDatosPersonalesDelRegistroYUsuarioAdmin() {
        assertThat(validator.validate(registro("ana@gmail.com"))).isEmpty();
        assertThat(validator.validate(usuario("ana@gmail.com"))).isEmpty();

        contieneCampo(validator.validate(registroConRun("19011022K")), "run");
        contieneCampo(validator.validate(registroConRun("19.011.022-2")), "run");
        contieneCampo(validator.validate(registroConRun("190110222")), "run", false);

        contieneCampo(validator.validate(registroConNombre("a".repeat(51))), "nombre");
        contieneCampo(validator.validate(registroConApellidos("a".repeat(101))), "apellidos");
        contieneCampo(validator.validate(registroConDireccion("a".repeat(301))), "direccion");
    }

    @Test
    void validaCodigoPrecioYStockCriticoDeProducto() {
        assertThat(validator.validate(producto("ECO-1", new BigDecimal("12.35"), 0, null))).isEmpty();
        contieneCampo(validator.validate(producto("AB", new BigDecimal("12.35"), 0, null)), "codigo");
        contieneCampo(validator.validate(producto("ECO-1", new BigDecimal("-0.01"), 0, null)), "precio");
        contieneCampo(validator.validate(producto("ECO-1", new BigDecimal("12.345"), 0, null)), "precio");
        contieneCampo(validator.validate(producto("ECO-1", new BigDecimal("12.35"), 0, -1)), "stockCritico");
    }

    @Test
    void limitaLaDireccionDeEnvioDeLaBoleta() {
        BoletaRequest request = new BoletaRequest(
                List.of(new ItemCompraRequest("producto-1", 1)), null, "a".repeat(301));

        contieneCampo(validator.validate(request), "direccionEnvio");
    }

    private RegistroRequest registro(String email) {
        return new RegistroRequest("Ana", "Pérez", RUN_VALIDO, null, "Región Metropolitana de Santiago",
                "Santiago", "Av. Central 123", email, "1234");
    }

    private RegistroRequest registroConRun(String run) {
        return new RegistroRequest("Ana", "Pérez", run, null, "Región Metropolitana de Santiago",
                "Santiago", "Av. Central 123", "ana@gmail.com", "1234");
    }

    private RegistroRequest registroConNombre(String nombre) {
        return new RegistroRequest(nombre, "Pérez", RUN_VALIDO, null, "Región Metropolitana de Santiago",
                "Santiago", "Av. Central 123", "ana@gmail.com", "1234");
    }

    private RegistroRequest registroConApellidos(String apellidos) {
        return new RegistroRequest("Ana", apellidos, RUN_VALIDO, null, "Región Metropolitana de Santiago",
                "Santiago", "Av. Central 123", "ana@gmail.com", "1234");
    }

    private RegistroRequest registroConDireccion(String direccion) {
        return new RegistroRequest("Ana", "Pérez", RUN_VALIDO, null, "Región Metropolitana de Santiago",
                "Santiago", direccion, "ana@gmail.com", "1234");
    }

    private UsuarioRequest usuario(String email) {
        return new UsuarioRequest("Ana", "Pérez", RUN_VALIDO, LocalDate.of(1995, 5, 21),
                "Región Metropolitana de Santiago", "Santiago", "Av. Central 123",
                email, "abcd", Rol.CLIENTE, true);
    }

    private UsuarioActualizarRequest usuarioActualizar(String email) {
        return new UsuarioActualizarRequest("Ana", "Pérez", RUN_VALIDO, null,
                "Región Metropolitana de Santiago", "Santiago", "Av. Central 123",
                email, null, Rol.CLIENTE, true);
    }

    private ProductoRequest producto(String codigo, BigDecimal precio, int stock, Integer stockCritico) {
        return new ProductoRequest("producto-de-prueba", codigo, "Producto de prueba", "Descripción", precio, stock,
                stockCritico, null, null, "categoria-1");
    }

    private <T> void assertaEmailInvalido(Set<ConstraintViolation<T>> infracciones) {
        contieneCampo(infracciones, "email");
    }

    private <T> void contieneCampo(Set<ConstraintViolation<T>> infracciones, String campo, boolean esperado) {
        boolean existe = infracciones.stream().anyMatch(
                infraccion -> infraccion.getPropertyPath().toString().equals(campo));
        assertThat(existe).isEqualTo(esperado);
    }

    private <T> void contieneCampo(Set<ConstraintViolation<T>> infracciones, String campo) {
        contieneCampo(infracciones, campo, true);
    }
}
