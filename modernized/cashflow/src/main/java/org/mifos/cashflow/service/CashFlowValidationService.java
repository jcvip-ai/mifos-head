package org.mifos.cashflow.service;

import java.math.BigDecimal;
import java.time.LocalDate;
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

/** Legacy CashFlowValidator; one entry point, fixed order (BR4.1). */
@Service
public class CashFlowValidationService {

    private final CumulativeCashFlowCalculator calculator;

    public CashFlowValidationService(CumulativeCashFlowCalculator calculator) {
        this.calculator = calculator;
    }

    public List<ValidationError> validate(CashFlowFormModel form) {
        List<ValidationError> errors = new ArrayList<>();
        List<MonthLine> months = form.monthsOrEmpty();
        for (MonthLine line : months) {
            if (line.expense() == null) {
                errors.add(monthError(CashFlowConstants.EMPTY_EXPENSE, "Please specify expense for {0} {1}.", line));
            }
            if (line.revenue() == null) {
                errors.add(monthError(CashFlowConstants.EMPTY_REVENUE, "Please specify revenue for {0} {1}.", line));
            }
            if (line.notes() != null && !line.notes().isEmpty()
                    && line.notes().length() > CashFlowConstants.NOTES_MAX_LENGTH) {
                errors.add(monthError(CashFlowConstants.EMPTY_NOTES,
                        "Notes should be less than 300 characters for {0} {1}.", line));
            }
        }
        if (errors.isEmpty()) {
            for (MonthLine line : months) {
                if (calculator.cumulativeUpTo(months, line.month()).signum() <= 0) {
                    errors.add(monthError(CashFlowConstants.CUMULATIVE_NOT_POSITIVE,
                            "Cumulative cash flow for {0} {1} should be greater than zero", line));
                }
            }
        }
        if (form.captureCapitalLiabilityInfo()) {
            validateCapital(form.totalCapital(), errors);
            validateLiability(form.totalLiability(), errors);
        }
        validateIndebtedness(form, errors);
        return errors;
    }

    /** Only meaningful when {@link #validate} returned no errors. */
    public Totals totalsOf(CashFlowFormModel form) {
        BigDecimal expenses = BigDecimal.ZERO;
        BigDecimal revenues = BigDecimal.ZERO;
        for (MonthLine line : form.monthsOrEmpty()) {
            expenses = expenses.add(line.expense());
            revenues = revenues.add(line.revenue());
        }
        return new Totals(expenses, revenues);
    }

    private void validateCapital(BigDecimal capital, List<ValidationError> errors) {
        if (capital == null) {
            errors.add(plain(CashFlowConstants.CAPITAL_EMPTY, "Please specify the total capital"));
        } else if (capital.signum() <= 0) {
            errors.add(plain(CashFlowConstants.CAPITAL_NOT_POSITIVE, "Total Capital needs to be a value greater than zero"));
        }
    }

    private void validateLiability(BigDecimal liability, List<ValidationError> errors) {
        if (liability == null) {
            errors.add(plain(CashFlowConstants.LIABILITY_EMPTY, "Please specify the total liability"));
        } else if (liability.signum() < 0) {
            errors.add(plain(CashFlowConstants.LIABILITY_NEGATIVE, "Total Liability needs to be non negative"));
        }
    }

    private void validateIndebtedness(CashFlowFormModel f, List<ValidationError> errors) {
        boolean applies = f.captureCapitalLiabilityInfo() && f.indebtednessRatio() != null && f.indebtednessRatio() > 0
                && f.loanAmount() != null && f.months() != null
                && f.totalCapital() != null && f.totalCapital().signum() > 0 && f.totalLiability() != null;
        if (!applies) {
            return;
        }
        double computed = f.totalLiability().add(f.loanAmount()).multiply(CashFlowConstants.HUNDRED)
                .divide(f.totalCapital(), CashFlowConstants.RATIO_SCALE, CashFlowConstants.RATIO_ROUNDING).doubleValue();
        Double allowed = f.indebtednessRatio();
        if (Double.compare(computed, allowed) >= 0) {
            errors.add(new ValidationError(CashFlowConstants.INDEBTEDNESS_MORE_THAN_ALLOWED,
                    List.of(String.valueOf(computed), String.valueOf(allowed)),
                    "Indebtedness rate of the client is {0} which should be lesser than the allowable value of {1}"));
        }
    }

    private static ValidationError plain(String code, String text) {
        return new ValidationError(code, List.of(), text);
    }

    private static ValidationError monthError(String code, String text, MonthLine line) {
        LocalDate d = line.month();
        return new ValidationError(code,
                List.of(d.getMonth().getDisplayName(TextStyle.FULL, Locale.ENGLISH), Integer.toString(d.getYear())), text);
    }
}
