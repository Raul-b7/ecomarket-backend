package com.ecomarket.backend.model;

import java.util.Locale;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class RunValidador implements ConstraintValidator<RunValido, String> {

    @Override
    public boolean isValid(String valor, ConstraintValidatorContext context) {
        if (valor == null || valor.isBlank()) {
            return true;
        }

        String run = valor.trim().toUpperCase(Locale.ROOT);
        if (!run.matches("\\d{6,8}[0-9K]")) {
            return false;
        }

        String cuerpo = run.substring(0, run.length() - 1);
        return calcularDigitoVerificador(cuerpo).equals(run.substring(run.length() - 1));
    }

    private String calcularDigitoVerificador(String cuerpo) {
        int suma = 0;
        int multiplicador = 2;
        for (int indice = cuerpo.length() - 1; indice >= 0; indice--) {
            suma += Character.digit(cuerpo.charAt(indice), 10) * multiplicador;
            multiplicador = multiplicador == 7 ? 2 : multiplicador + 1;
        }

        int resto = 11 - suma % 11;
        if (resto == 11) {
            return "0";
        }
        if (resto == 10) {
            return "K";
        }
        return Integer.toString(resto);
    }
}
