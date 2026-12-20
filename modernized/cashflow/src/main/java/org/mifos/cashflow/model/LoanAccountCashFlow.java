package org.mifos.cashflow.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record LoanAccountCashFlow(BigDecimal totalCapital, BigDecimal totalLiability, List<Month> months) {

    public record Month(LocalDateTime dateTime, BigDecimal revenue, BigDecimal expense,
            BigDecimal cumulativeCashFlow, String notes) {
    }
}
