package org.mifos.cashflow.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CumulativeMonth(LocalDate month, BigDecimal revenue, BigDecimal expense, String notes,
                              BigDecimal cumulativeCashFlow) {
}
