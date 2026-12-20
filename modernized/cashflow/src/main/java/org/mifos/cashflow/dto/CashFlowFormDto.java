package org.mifos.cashflow.dto;

import java.math.BigDecimal;
import java.util.List;

public record CashFlowFormDto(List<MonthlyCashFlowItem> monthlyCashFlows, BigDecimal totalCapital,
                              BigDecimal totalLiability, boolean captureCapitalLiabilityInfo, BigDecimal loanAmount,
                              Double indebtednessRatio, BigDecimal totalExpenses, BigDecimal totalRevenues) {
}
