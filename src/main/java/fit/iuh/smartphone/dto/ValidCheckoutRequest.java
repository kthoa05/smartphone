package fit.iuh.smartphone.dto;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.*;

@Target({ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = CheckoutRequestValidator.class)
@Documented
public @interface ValidCheckoutRequest {
    String message() default "Invalid checkout request";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}
