package org.mifos.cashflow.model;

import java.math.BigDecimal;
import java.util.List;

/**
 * Form state. {@code months == null} means "no monthly details" (legacy CashFlowForm:53-75): in that case the
 * capital and liability are treated as zero regardless of the request values.
 */
public record CashFlowFormModel(boolean captureCapitalLiabilityInfo, BigDecimal loanAmount, Double indebtednessRatio,
                                BigDecimal totalCapital, BigDecimal totalLiability, List<MonthLine> months) {

    public static CashFlowFormModel of(boolean flag, BigDecimal loan, Double ratio, BigDecimal capital,
                                       BigDecimal liability, List<MonthLine> months) {
        if (months == null) {
            return new CashFlowFormModel(flag, loan, ratio, BigDecimal.ZERO, BigDecimal.ZERO, null);
        }
        return new CashFlowFormModel(flag, loan, ratio, capital, liability, List.copyOf(months));
    }

    public List<MonthLine> monthsOrEmpty() {
        return months == null ? List.of() : months;
    }
}
