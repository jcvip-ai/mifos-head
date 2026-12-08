package org.mifos.cashflow.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 現金流表單。monthlyCashFlows 為 null（缺省）與 []（有明細但無月份）語意不同（BR4.4、BR4.5）。
 * 其他程式一律使用 getMonthlyCashFlows／getTotalCapital／getTotalLiability，不直接用 record 存取子。
 */
public record CashFlowForm(List<MonthlyCashFlowForm> monthlyCashFlows, boolean captureCapitalLiabilityInfo,
        BigDecimal loanAmount, BigDecimal indebtednessRatio, BigDecimal totalCapital, BigDecimal totalLiability) {

    public List<MonthlyCashFlowForm> getMonthlyCashFlows() {
        return monthlyCashFlows == null ? List.of() : monthlyCashFlows;
    }

    public BigDecimal getTotalCapital() {
        return monthlyCashFlows == null ? BigDecimal.ZERO : totalCapital;
    }

    public BigDecimal getTotalLiability() {
        return monthlyCashFlows == null ? BigDecimal.ZERO : totalLiability;
    }

    public boolean shouldValidateIndebtednessRate() {
        BigDecimal capital = getTotalCapital();
        return captureCapitalLiabilityInfo
                && indebtednessRatio != null && indebtednessRatio.compareTo(BigDecimal.ZERO) > 0
                && loanAmount != null
                && monthlyCashFlows != null
                && capital != null && capital.compareTo(BigDecimal.ZERO) > 0
                && getTotalLiability() != null;
    }

    /** 累計＝日期 ≤ 該月的所有月份 (revenue − expense) 加總；呼叫端須確保 revenue、expense 非空值。 */
    public BigDecimal cumulativeCashFlow(LocalDate month) {
        BigDecimal sum = BigDecimal.ZERO;
        for (MonthlyCashFlowForm m : getMonthlyCashFlows()) {
            if (!m.month().isAfter(month)) {
                sum = sum.add(m.revenue().subtract(m.expense()));
            }
        }
        return sum;
    }
}
