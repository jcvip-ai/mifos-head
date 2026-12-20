package org.mifos.cashflow.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record MonthlyCashFlowItem(LocalDateTime dateTime, BigDecimal revenue, BigDecimal expenses, String notes,
                                  BigDecimal cumulativeCashFlow) {
}
