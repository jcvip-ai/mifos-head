package org.mifos.cashflow.model;

import java.math.BigDecimal;
import java.util.List;

public record ValidationResult(List<ValidationError> errors, BigDecimal totalRevenues, BigDecimal totalExpenses) {

    public record Totals(BigDecimal totalRevenues, BigDecimal totalExpenses) {
    }
}
