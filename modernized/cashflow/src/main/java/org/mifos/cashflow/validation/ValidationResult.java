package org.mifos.cashflow.validation;

import java.math.BigDecimal;
import java.util.List;

public record ValidationResult(List<ValidationError> errors, BigDecimal totalExpenses, BigDecimal totalRevenues) {
}
