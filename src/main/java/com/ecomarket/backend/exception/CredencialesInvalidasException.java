package com.ecomarket.backend.exception;

/** Se lanza cuando el email o la contraseña del login no son correctos (responde 401). */
public class CredencialesInvalidasException extends RuntimeException {

    public CredencialesInvalidasException(String mensaje) {
        super(mensaje);
    }
}
