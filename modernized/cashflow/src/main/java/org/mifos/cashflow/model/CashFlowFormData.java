package org.mifos.cashflow.model;

public record CashFlowFormData(boolean captureCapitalLiabilityInfo, Double loanAmount, Double indebtednessRatio,
                               CashFlowData cashFlowDetail) {
}
