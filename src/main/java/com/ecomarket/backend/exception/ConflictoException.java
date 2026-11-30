package com.ecomarket.backend.exception;

/**
 * Se lanza cuando la petición choca con el estado actual de los datos (responde 409).
 * Por ejemplo: email o slug duplicado, o categoría con productos.
 */
public class ConflictoException extends RuntimeException {

    public ConflictoException(String mensaje) {
        super(mensaje);
    }
}
