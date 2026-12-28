package edu.sst.campusequipmentlending.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Class-level constraint for {@link PatchRequest} DTOs: every property that was present in the
 * JSON body with an explicit {@code null} value is reported as a field error. Omitted properties
 * are not affected and stay unchanged.
 */
@Documented
@Constraint(validatedBy = NoExplicitNullsValidator.class)
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface NoExplicitNulls {

    String message() default "must not be null";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
