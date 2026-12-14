package org.mifos.cashflow.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public record MonthlyEntry(LocalDate monthDate, BigDecimal revenue, BigDecimal expense, String notes) {
}
