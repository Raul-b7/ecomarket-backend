package com.ecomarket.backend.exception;

/** Se lanza cuando se intenta comprar más unidades de las disponibles (responde 409). */
public class StockInsuficienteException extends ConflictoException {

    public StockInsuficienteException(String producto, int disponible, int solicitado) {
        super("Stock insuficiente para '" + producto + "': disponible " + disponible + ", solicitado " + solicitado);
    }
}
