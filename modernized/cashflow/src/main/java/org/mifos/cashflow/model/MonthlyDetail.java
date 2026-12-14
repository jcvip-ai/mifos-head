package org.mifos.cashflow.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public record MonthlyDetail(LocalDate monthDate, BigDecimal cumulativeCashFlow, String notes, BigDecimal revenue,
                            BigDecimal expenses) {
}
