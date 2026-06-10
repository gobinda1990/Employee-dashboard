package comtax.gov.webapp.util;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.*;

@Target({ ElementType.FIELD })
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = NotEmptyListValidator.class)
@Documented
public @interface NotEmptyList {

    String message() default "List cannot be null or empty";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}