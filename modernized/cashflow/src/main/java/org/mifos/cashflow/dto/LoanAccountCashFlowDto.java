package org.mifos.cashflow.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record LoanAccountCashFlowDto(BigDecimal totalCapital, BigDecimal totalLiability,
                                     List<Month> monthlyCashFlows) {
    public record Month(LocalDateTime dateTime, BigDecimal cumulativeCashFlow) {
    }
}
