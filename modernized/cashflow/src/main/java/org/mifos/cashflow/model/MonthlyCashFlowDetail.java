package org.mifos.cashflow.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record MonthlyCashFlowDetail(LocalDateTime dateTime, BigDecimal revenue, BigDecimal expense, String notes) {
}
