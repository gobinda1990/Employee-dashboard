package comtax.gov.webapp.util;


import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.util.Collection;

public class NotEmptyListValidator implements ConstraintValidator<NotEmptyList, Collection<?>> {

    @Override
    public boolean isValid(Collection<?> value, ConstraintValidatorContext context) {
        // Null or empty list → invalid
        return value != null && !value.isEmpty();
    }
}
