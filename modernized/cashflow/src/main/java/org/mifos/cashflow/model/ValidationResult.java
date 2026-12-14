package org.mifos.cashflow.model;

import java.math.BigDecimal;
import java.util.List;

/** Totals are null when errors exist (BR7.1). */
public record ValidationResult(List<ValidationError> errors, BigDecimal totalRevenues, BigDecimal totalExpenses) {

    public boolean hasErrors() {
        return !errors.isEmpty();
    }
}
