package org.mifos.cashflow.model;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Hard-coded values and error codes of the legacy org.mifos.platform.cashflow.CashFlowConstants. */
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

    public static final int MONTHS_BEFORE = 1;
    public static final int MONTHS_AFTER = 1;
    public static final int NOTES_MAX_LENGTH = 300;
    public static final BigDecimal HUNDRED = BigDecimal.valueOf(100);
    public static final int RATIO_SCALE = 2;
    public static final RoundingMode RATIO_ROUNDING = RoundingMode.HALF_EVEN;
    public static final int REPAYMENT_SCALE = 2;
    public static final RoundingMode REPAYMENT_ROUNDING = RoundingMode.HALF_UP;

    private CashFlowConstants() {
    }
}
