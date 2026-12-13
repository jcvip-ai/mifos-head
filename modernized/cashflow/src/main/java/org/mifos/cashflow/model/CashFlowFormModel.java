package org.mifos.cashflow.model;

import java.math.BigDecimal;
import java.util.List;

/** 舊 CashFlowForm.java:53-75（BR3.1）：monthlyCashFlows 為 null 代表「缺席」。 */
public record CashFlowFormModel(boolean captureCapitalLiabilityInfo, BigDecimal loanAmount, Double indebtednessRatio,
                                BigDecimal totalCapital, BigDecimal totalLiability, List<MonthLine> monthlyCashFlows) {

    /** 無月明細（缺席或 null）時，總資本與總負債視為 0 並忽略請求值；空清單則取請求值。 */
    public CashFlowFormModel normalized() {
        if (monthlyCashFlows == null) {
            return new CashFlowFormModel(captureCapitalLiabilityInfo, loanAmount, indebtednessRatio,
                    BigDecimal.ZERO, BigDecimal.ZERO, List.of());
        }
        return this;
    }
}
