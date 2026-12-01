package exam.mobile.s67130500006.dtos;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Validates that no duplicate productId entries appear in the order items list.
 */
@Documented
@Constraint(validatedBy = UniqueProductIdsValidator.class)
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
public @interface UniqueProductIds {
    String message() default "Duplicate productId is not allowed in the same order";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
