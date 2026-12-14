package org.mifos.cashflow.api.dto;

import java.math.BigDecimal;

public record ValidateResponse(BigDecimal totalRevenues, BigDecimal totalExpenses) {
}
