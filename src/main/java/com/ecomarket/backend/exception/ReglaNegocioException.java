package com.ecomarket.backend.exception;

/**
 * Se lanza cuando los datos son válidos en forma pero no cumplen una regla del negocio
 * (responde 400). Por ejemplo: carrito vacío o cupón inexistente.
 */
public class ReglaNegocioException extends RuntimeException {

    public ReglaNegocioException(String mensaje) {
        super(mensaje);
    }
}
