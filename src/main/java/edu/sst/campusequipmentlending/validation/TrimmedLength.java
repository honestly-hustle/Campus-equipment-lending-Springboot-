package edu.sst.campusequipmentlending.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Validates that a string is non-blank and that its length <em>after trimming</em> is within
 * {@link #min()} and {@link #max()} (inclusive).
 *
 * <p>{@code null} is considered valid so the constraint can be combined with {@code @NotNull}
 * on required fields and still be used on optional PATCH fields.</p>
 */
@Documented
@Constraint(validatedBy = TrimmedLengthValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.TYPE_USE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
public @interface TrimmedLength {

    int min() default 1;

    int max() default Integer.MAX_VALUE;

    String message() default "must be between {min} and {max} characters after trimming";

    String blankMessage() default "must not be blank";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
