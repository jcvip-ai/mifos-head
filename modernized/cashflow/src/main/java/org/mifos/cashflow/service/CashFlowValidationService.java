package org.mifos.cashflow.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.mifos.cashflow.model.CashFlowConstants;
import org.mifos.cashflow.model.CashFlowFormModel;
import org.mifos.cashflow.model.MonthLine;
import org.mifos.cashflow.model.Totals;
import org.mifos.cashflow.model.ValidationError;
import org.springframework.stereotype.Service;

/** 舊 CashFlowValidator.java:36-161（兩個入口合一，BR4.1）。 */
@Service
public class CashFlowValidationService {
    private final CumulativeCashFlowCalculator calculator;

    public CashFlowValidationService(CumulativeCashFlowCalculator calculator) {
        this.calculator = calculator;
    }

    /** 呼叫端須先 {@link CashFlowFormModel#normalized()}。 */
    public List<ValidationError> validate(CashFlowFormModel form) {
        List<ValidationError> errors = new ArrayList<>();
        List<MonthLine> months = form.monthlyCashFlows() == null ? List.of() : form.monthlyCashFlows();
        for (MonthLine line : months) {
            validateMonth(line, errors);
        }
        if (errors.isEmpty()) {
            for (MonthLine line : months) {
                if (calculator.cumulativeAt(months, line.month()).signum() <= 0) {
                    errors.add(monthError(CashFlowConstants.CUMULATIVE_NOT_POSITIVE, line,
                            "Cumulative cash flow for {0} {1} should be greater than zero"));
                }
            }
        }
        if (form.captureCapitalLiabilityInfo()) {
            validateCapitalAndLiability(form, errors);
        }
        validateIndebtedness(form, errors);
        return errors;
    }

    /** 只在無錯誤時由呼叫端採用（BR4.6）。 */
    public Totals totalsOf(CashFlowFormModel form) {
        BigDecimal expenses = BigDecimal.ZERO;
        BigDecimal revenues = BigDecimal.ZERO;
        if (form.monthlyCashFlows() != null) {
            for (MonthLine line : form.monthlyCashFlows()) {
                expenses = expenses.add(line.expense());
                revenues = revenues.add(line.revenue());
            }
        }
        return new Totals(expenses, revenues);
    }

    private void validateMonth(MonthLine line, List<ValidationError> errors) {
        if (line.expense() == null) {
            errors.add(monthError(CashFlowConstants.EMPTY_EXPENSE, line, "Please specify expense for {0} {1}."));
        }
        if (line.revenue() == null) {
            errors.add(monthError(CashFlowConstants.EMPTY_REVENUE, line, "Please specify revenue for {0} {1}."));
        }
        if (line.notes() != null && !line.notes().isEmpty() && line.notes().length() > CashFlowConstants.NOTES_MAX_LENGTH) {
            errors.add(monthError(CashFlowConstants.EMPTY_NOTES, line, "Notes should be less than 300 characters for {0} {1}."));
        }
    }

    private ValidationError monthError(String code, MonthLine line, String defaultText) {
        return new ValidationError(code, List.of(line.month().getMonth().getDisplayName(TextStyle.FULL, Locale.ENGLISH),
                Integer.toString(line.month().getYear())), defaultText);
    }

    private void validateCapitalAndLiability(CashFlowFormModel form, List<ValidationError> errors) {
        BigDecimal capital = form.totalCapital();
        if (capital == null) {
            errors.add(new ValidationError(CashFlowConstants.CAPITAL_EMPTY, List.of(), "Please specify the total capital"));
        } else if (capital.signum() <= 0) {
            errors.add(new ValidationError(CashFlowConstants.CAPITAL_NOT_POSITIVE, List.of(),
                    "Total Capital needs to be a value greater than zero"));
        }
        BigDecimal liability = form.totalLiability();
        if (liability == null) {
            errors.add(new ValidationError(CashFlowConstants.LIABILITY_EMPTY, List.of(), "Please specify the total liability"));
        } else if (liability.signum() < 0) {
            errors.add(new ValidationError(CashFlowConstants.LIABILITY_NEGATIVE, List.of(),
                    "Total Liability needs to be non negative"));
        }
    }

    /** BR3.2 條件與 BR4.5：先轉雙精度再比較（等於也算錯）。 */
    private void validateIndebtedness(CashFlowFormModel form, List<ValidationError> errors) {
        Double allowed = form.indebtednessRatio();
        if (!form.captureCapitalLiabilityInfo() || allowed == null || allowed <= 0 || form.loanAmount() == null
                || form.monthlyCashFlows() == null || form.totalCapital() == null || form.totalCapital().signum() <= 0
                || form.totalLiability() == null) {
            return;
        }
        double computed = form.totalLiability().add(form.loanAmount()).multiply(CashFlowConstants.HUNDRED)
                .divide(form.totalCapital(), CashFlowConstants.INDEBTEDNESS_SCALE, RoundingMode.HALF_EVEN).doubleValue();
        if (Double.compare(computed, allowed) >= 0) {
            errors.add(new ValidationError(CashFlowConstants.INDEBTEDNESS_MORE_THAN_ALLOWED,
                    List.of(String.valueOf(computed), String.valueOf(allowed)),
                    "Indebtedness rate of the client is {0} which should be lesser than the allowable value of {1}"));
        }
    }
}
