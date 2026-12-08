package org.mifos.cashflow.model;

import java.math.BigDecimal;
import java.util.List;

public record CashFlowInput(boolean captureCapitalLiabilityInfo, BigDecimal loanAmount, Double indebtednessRatio,
                            BigDecimal totalCapital, BigDecimal totalLiability, List<MonthlyCashFlowItem> months) {

    /** 舊 FORM:61-75：明細缺席時視為 0。 */
    public BigDecimal effectiveCapital() {
        return months == null ? BigDecimal.ZERO : totalCapital;
    }

    public BigDecimal effectiveLiability() {
        return months == null ? BigDecimal.ZERO : totalLiability;
    }
}
