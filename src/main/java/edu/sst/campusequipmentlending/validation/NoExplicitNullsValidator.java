package edu.sst.campusequipmentlending.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.util.Set;

public class NoExplicitNullsValidator implements ConstraintValidator<NoExplicitNulls, PatchRequest> {

    @Override
    public boolean isValid(PatchRequest request, ConstraintValidatorContext context) {
        if (request == null) {
            return true;
        }
        Set<String> nullFields = request.explicitNullFields();
        if (nullFields.isEmpty()) {
            return true;
        }
        context.disableDefaultConstraintViolation();
        String template = context.getDefaultConstraintMessageTemplate();
        for (String field : nullFields) {
            context.buildConstraintViolationWithTemplate(template)
                    .addPropertyNode(field)
                    .addConstraintViolation();
        }
        return false;
    }
}
