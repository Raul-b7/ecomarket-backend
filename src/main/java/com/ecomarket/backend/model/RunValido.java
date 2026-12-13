package com.ecomarket.backend.model;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

@Documented
@Constraint(validatedBy = RunValidador.class)
@Target({ ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT, ElementType.ANNOTATION_TYPE })
@Retention(RetentionPolicy.RUNTIME)
public @interface RunValido {

    String message() default "El RUN debe tener entre 7 y 9 caracteres, sin puntos ni guion, y un dígito verificador válido";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
