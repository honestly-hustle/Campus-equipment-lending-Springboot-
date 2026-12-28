package edu.sst.campusequipmentlending.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class TrimmedLengthValidator implements ConstraintValidator<TrimmedLength, String> {

    private int min;
    private int max;
    private String blankMessage;

    @Override
    public void initialize(TrimmedLength annotation) {
        this.min = annotation.min();
        this.max = annotation.max();
        this.blankMessage = annotation.blankMessage();
    }

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null) {
            return true;
        }
        int length = value.trim().length();
        if (length == 0) {
            context.disableDefaultConstraintViolation();
            context.buildConstraintViolationWithTemplate(blankMessage).addConstraintViolation();
            return false;
        }
        return length >= min && length <= max;
    }
}
