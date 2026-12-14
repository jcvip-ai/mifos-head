package org.mifos.cashflow.service;

import java.util.List;
import org.mifos.cashflow.model.ValidationError;

/** Business validation failure, answered with 422. */
public class ValidationFailedException extends RuntimeException {

    private final transient List<ValidationError> errors;

    public ValidationFailedException(List<ValidationError> errors) {
        super("validation failed");
        this.errors = List.copyOf(errors);
    }

    public List<ValidationError> getErrors() {
        return errors;
    }
}
