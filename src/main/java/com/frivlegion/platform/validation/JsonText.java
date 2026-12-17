package com.frivlegion.platform.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * The annotated string must be a single, well-formed JSON document (#62).
 * {@code null} is considered valid; combine with {@code @NotNull} to require a value.
 */
@Documented
@Constraint(validatedBy = JsonTextValidator.class)
@Target({ElementType.FIELD, ElementType.METHOD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface JsonText {

    String message() default "must be a valid JSON document";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
