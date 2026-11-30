package com.ecomarket.backend.model;

/** Roles del sistema. */
public enum Rol {
    /** Acceso total. */
    ADMIN,
    /** Solo ve la lista y el detalle de productos y de órdenes. */
    VENDEDOR,
    /** Solo accede a la tienda. */
    CLIENTE
}
