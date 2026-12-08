package org.mifos.cashflow.model;

import java.math.BigDecimal;
import java.util.List;

public record LoanAccountCashFlow(List<AdjustedMonthlyCashFlow> monthlyCashFlow, BigDecimal totalCapital,
        BigDecimal totalLiability) {
}
