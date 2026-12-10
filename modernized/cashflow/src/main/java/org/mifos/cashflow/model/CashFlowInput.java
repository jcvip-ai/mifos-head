package org.mifos.cashflow.model;

import java.math.BigDecimal;
import java.util.List;

/** months 為 null（缺席）與空清單是不同狀態。 */
public record CashFlowInput(boolean captureCapitalLiabilityInfo, BigDecimal loanAmount, Double indebtednessRatio,
                            BigDecimal totalCapital, BigDecimal totalLiability, List<MonthlyCashFlowItem> months) {

    /** 舊 CashFlowForm.getTotalCapital：明細缺席時為 0（FORM:61-67）。 */
    public BigDecimal effectiveCapital() {
        return months == null ? BigDecimal.ZERO : totalCapital;
    }

    /** 舊 CashFlowForm.getTotalLiability：明細缺席時為 0（FORM:69-75）。 */
    public BigDecimal effectiveLiability() {
        return months == null ? BigDecimal.ZERO : totalLiability;
    }
}
