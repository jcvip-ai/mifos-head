package org.mifos.cashflow.validation;

public final class ErrorCodes {
    public static final String EMPTY_EXPENSE = "CashFlowForm.monthlyCashFlows.expense";
    public static final String EMPTY_REVENUE = "CashFlowForm.monthlyCashFlows.revenue";
    public static final String EMPTY_NOTES = "CashFlowForm.monthlyCashFlows.notes";
    public static final String CUMULATIVE_CASH_FLOW = "cashFlowForm.cumulativeCashFlow.should.be.greater.than.zero";
    public static final String TOTAL_CAPITAL_EMPTY = "cashFlowForm.totalCapital.should.not.be.empty";
    public static final String TOTAL_CAPITAL_ZERO = "cashFlowForm.totalCapital.should.be.greater.than.zero";
    public static final String TOTAL_LIABILITY_EMPTY = "cashFlowForm.totalLiability.should.not.be.empty";
    public static final String TOTAL_LIABILITY_NEGATIVE = "cashFlowForm.totalLiability.should.be.non.negative";
    public static final String INDEBTEDNESS_RATIO = "cashFlowForm.indebtednessRatio.more.than.allowed";

    private ErrorCodes() {
    }
}
