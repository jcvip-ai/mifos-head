package org.mifos.cashflow.model;

import java.util.List;
import java.util.Map;

/** Business validation error; defaultText is only a fallback when the message key is missing (BR8.1). */
public record ValidationError(String code, List<Object> args, String defaultText) {

    public static final String EXPENSE = "CashFlowForm.monthlyCashFlows.expense";
    public static final String REVENUE = "CashFlowForm.monthlyCashFlows.revenue";
    public static final String NOTES = "CashFlowForm.monthlyCashFlows.notes";
    public static final String CUMULATIVE = "cashFlowForm.cumulativeCashFlow.should.be.greater.than.zero";
    public static final String CAPITAL_POSITIVE = "cashFlowForm.totalCapital.should.be.greater.than.zero";
    public static final String LIABILITY_NON_NEGATIVE = "cashFlowForm.totalLiability.should.be.non.negative";
    public static final String CAPITAL_EMPTY = "cashFlowForm.totalCapital.should.not.be.empty";
    public static final String LIABILITY_EMPTY = "cashFlowForm.totalLiability.should.not.be.empty";
    public static final String RATIO = "cashFlowForm.indebtednessRatio.more.than.allowed";
    public static final String MAX_MONTHS = "cashFlowForm.numberOfMonths.should.not.exceed.maximum";

    private static final Map<String, String> DEFAULTS = Map.of(
            EXPENSE, "Please specify expense for {0} {1}.",
            REVENUE, "Please specify revenue for {0} {1}.",
            NOTES, "Notes should be less than 300 characters for {0} {1}.",
            CUMULATIVE, "Cumulative cash flow for {0} {1} should be greater than zero.",
            CAPITAL_POSITIVE, "Total Capital needs to be a value greater than zero.",
            LIABILITY_NON_NEGATIVE, "Total Liability needs to be non negative.",
            CAPITAL_EMPTY, "Please specify the total capital.",
            LIABILITY_EMPTY, "Please specify the total liability.",
            RATIO, "Indebtedness rate of the client is {0} % which is greater than allowed value of {1} %.",
            MAX_MONTHS, "Number of months should not be greater than {0}.");

    public static ValidationError of(String code, Object... args) {
        return new ValidationError(code, List.of(args), DEFAULTS.get(code));
    }
}
