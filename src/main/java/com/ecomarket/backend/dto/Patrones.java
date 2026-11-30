package com.ecomarket.backend.dto;

/** Expresiones regulares compartidas por las validaciones. */
public final class Patrones {

    /** Slug: minúsculas, números y guiones, por ejemplo "miel-organica-500g". */
    public static final String SLUG = "^[a-z0-9]+(-[a-z0-9]+)*$";
    public static final String SLUG_MENSAJE = "El slug solo admite minúsculas, números y guiones (ej: miel-organica-500g)";

    private Patrones() {
    }
}
