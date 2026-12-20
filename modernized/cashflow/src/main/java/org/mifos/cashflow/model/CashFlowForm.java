package org.mifos.cashflow.model;

import java.math.BigDecimal;
import java.math.RoundingMode;

public record CashFlowForm(boolean captureCapitalLiabilityInfo, BigDecimal loanAmount, BigDecimal indebtednessRatio,
        CashFlowDetail cashFlowDetail, BigDecimal totalRevenues, BigDecimal totalExpenses) {

    public BigDecimal totalCapital() {
        return cashFlowDetail == null ? BigDecimal.ZERO : cashFlowDetail.totalCapital();
    }

    public BigDecimal totalLiability() {
        return cashFlowDetail == null ? BigDecimal.ZERO : cashFlowDetail.totalLiability();
    }

    public boolean shouldValidateIndebtednessRate() {
        return captureCapitalLiabilityInfo && indebtednessRatio != null && indebtednessRatio.signum() > 0
                && loanAmount != null && cashFlowDetail != null && cashFlowDetail.validForIndebtednessRatio();
    }

    public BigDecimal computeRepaymentCapacity(BigDecimal totalInstallment) {
        return totalBalance().add(loanAmount).multiply(BigDecimal.valueOf(100))
                .divide(totalInstallment, 2, RoundingMode.HALF_UP);
    }

    public BigDecimal totalBalance() {
        return totalRevenues.subtract(totalExpenses);
    }
}
