package org.mifos.cashflow.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public record MonthlyCashFlowItem(LocalDate month, BigDecimal revenue, BigDecimal expense, String notes) {
}
