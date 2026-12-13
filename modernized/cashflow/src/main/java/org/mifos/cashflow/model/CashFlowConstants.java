package org.mifos.cashflow.model;

import java.math.BigDecimal;

/** 舊 cashflow/.../CashFlowConstants.java:26-45 的錯誤碼與寫死值。 */
public final class CashFlowConstants {
    public static final String EMPTY_EXPENSE = "CashFlowForm.monthlyCashFlows.expense";
    public static final String EMPTY_REVENUE = "CashFlowForm.monthlyCashFlows.revenue";
    public static final String EMPTY_NOTES = "CashFlowForm.monthlyCashFlows.notes";
    public static final String CUMULATIVE_NOT_POSITIVE = "cashFlowForm.cumulativeCashFlow.should.be.greater.than.zero";
    public static final String CAPITAL_EMPTY = "cashFlowForm.totalCapital.should.not.be.empty";
    public static final String CAPITAL_NOT_POSITIVE = "cashFlowForm.totalCapital.should.be.greater.than.zero";
    public static final String LIABILITY_EMPTY = "cashFlowForm.totalLiability.should.not.be.empty";
    public static final String LIABILITY_NEGATIVE = "cashFlowForm.totalLiability.should.be.non.negative";
    public static final String INDEBTEDNESS_MORE_THAN_ALLOWED = "cashFlowForm.indebtednessRatio.more.than.allowed";
    public static final String REQUEST_INVALID = "cashFlow.request.invalid";
    public static final String INTERNAL_ERROR = "cashFlow.internal.error";

    public static final int MONTHS_BEFORE_FIRST = 1;
    public static final int MONTHS_AFTER_LAST = 1;
    public static final int NOTES_MAX_LENGTH = 300;
    public static final int INDEBTEDNESS_SCALE = 2;
    public static final int REPAYMENT_SCALE = 2;
    public static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private CashFlowConstants() {
    }
}
