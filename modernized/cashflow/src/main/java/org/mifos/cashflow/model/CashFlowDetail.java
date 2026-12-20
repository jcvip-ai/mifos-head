package org.mifos.cashflow.model;

import java.math.BigDecimal;
import java.util.List;

public record CashFlowDetail(BigDecimal totalCapital, BigDecimal totalLiability,
        List<MonthlyCashFlowDetail> monthlyCashFlows) {

    public CashFlowDetail {
        monthlyCashFlows = monthlyCashFlows == null ? List.of() : List.copyOf(monthlyCashFlows);
    }

    /** Sum of (revenue - expense) of every month whose dateTime is not after the given month (CD:53-61). */
    public BigDecimal cumulativeCashFlow(MonthlyCashFlowDetail month) {
        BigDecimal total = BigDecimal.ZERO;
        for (MonthlyCashFlowDetail other : monthlyCashFlows) {
            if (!other.dateTime().isAfter(month.dateTime())) {
                total = total.add(orZero(other.revenue())).subtract(orZero(other.expense()));
            }
        }
        return total;
    }

    public boolean validForIndebtednessRatio() {
        return totalCapital != null && totalCapital.signum() > 0 && totalLiability != null;
    }

    private static BigDecimal orZero(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
