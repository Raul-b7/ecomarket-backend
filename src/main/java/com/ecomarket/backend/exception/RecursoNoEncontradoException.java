package com.ecomarket.backend.exception;

/** Se lanza cuando un recurso pedido no existe (responde 404). */
public class RecursoNoEncontradoException extends RuntimeException {

    public RecursoNoEncontradoException(String recurso, String id) {
        super(recurso + " no encontrado(a): " + id);
    }
}
