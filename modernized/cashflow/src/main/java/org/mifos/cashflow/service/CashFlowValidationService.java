package org.mifos.cashflow.service;

import java.math.BigDecimal;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.mifos.cashflow.model.CashFlowInput;
import org.mifos.cashflow.model.MonthlyCashFlowItem;
import org.mifos.cashflow.model.ValidationError;
import org.springframework.stereotype.Service;

/** 舊 CashFlowValidator.validateCaptureCashFlow（VAL:36-151）；不用 Bean Validation。 */
@Service
public class CashFlowValidationService {

    static final String EMPTY_EXPENSE = "CashFlowForm.monthlyCashFlows.expense";
    static final String EMPTY_REVENUE = "CashFlowForm.monthlyCashFlows.revenue";
    static final String EMPTY_NOTES = "CashFlowForm.monthlyCashFlows.notes";
    static final String CUMULATIVE = "cashFlowForm.cumulativeCashFlow.should.be.greater.than.zero";
    static final String CAPITAL_EMPTY = "cashFlowForm.totalCapital.should.not.be.empty";
    static final String CAPITAL_ZERO = "cashFlowForm.totalCapital.should.be.greater.than.zero";
    static final String LIABILITY_EMPTY = "cashFlowForm.totalLiability.should.not.be.empty";
    static final String LIABILITY_NEGATIVE = "cashFlowForm.totalLiability.should.be.non.negative";
    static final String INDEBTEDNESS = "cashFlowForm.indebtednessRatio.more.than.allowed";
    /** notes 長度上限（舊 VAL:145）。 */
    private static final int NOTES_MAX = 300;

    private final CashFlowCalculator calculator;

    public CashFlowValidationService(CashFlowCalculator calculator) {
        this.calculator = calculator;
    }

    public List<ValidationError> validate(CashFlowInput input) {
        List<ValidationError> errors = new ArrayList<>();
        List<MonthlyCashFlowItem> months = input.months() == null ? List.of() : input.months();
        for (MonthlyCashFlowItem m : months) {
            if (m.expense() == null) {
                errors.add(error(EMPTY_EXPENSE, m));
            }
            if (m.revenue() == null) {
                errors.add(error(EMPTY_REVENUE, m));
            }
            if (m.notes() != null && !m.notes().isEmpty() && m.notes().length() > NOTES_MAX) {
                errors.add(error(EMPTY_NOTES, m));
            }
        }
        if (errors.isEmpty()) {
            for (MonthlyCashFlowItem m : months) {
                if (calculator.cumulativeCashFlow(months, m.month()).compareTo(BigDecimal.ZERO) <= 0) {
                    errors.add(error(CUMULATIVE, m));
                }
            }
        }
        if (input.captureCapitalLiabilityInfo()) {
            validateCapital(input.effectiveCapital(), errors);
            validateLiability(input.effectiveLiability(), errors);
        }
        validateIndebtedness(input, errors);
        return errors;
    }

    private void validateCapital(BigDecimal capital, List<ValidationError> errors) {
        if (capital == null) {
            errors.add(plain(CAPITAL_EMPTY));
        } else if (capital.doubleValue() <= 0) {
            errors.add(plain(CAPITAL_ZERO));
        }
    }

    private void validateLiability(BigDecimal liability, List<ValidationError> errors) {
        if (liability == null) {
            errors.add(plain(LIABILITY_EMPTY));
        } else if (liability.doubleValue() < 0) {
            errors.add(plain(LIABILITY_NEGATIVE));
        }
    }

    /** 舊 CashFlowForm.shouldForValidateIndebtednessRate（FORM:101-104）與 VAL:85-99。 */
    private void validateIndebtedness(CashFlowInput in, List<ValidationError> errors) {
        BigDecimal capital = in.effectiveCapital();
        BigDecimal liability = in.effectiveLiability();
        boolean applicable = in.captureCapitalLiabilityInfo() && in.indebtednessRatio() != null
                && in.indebtednessRatio() > 0 && in.loanAmount() != null && in.months() != null
                && capital != null && capital.doubleValue() > 0 && liability != null;
        if (!applicable) {
            return;
        }
        double calculated = calculator.indebtednessRate(liability, in.loanAmount(), capital).doubleValue();
        double allowed = in.indebtednessRatio();
        if (calculated >= allowed) {
            errors.add(new ValidationError(INDEBTEDNESS,
                    List.of(String.valueOf(calculated), String.valueOf(allowed)), INDEBTEDNESS));
        }
    }

    private static ValidationError plain(String code) {
        return new ValidationError(code, List.of(), code);
    }

    private static ValidationError error(String code, MonthlyCashFlowItem m) {
        String monthName = m.month().getMonth().getDisplayName(TextStyle.FULL, Locale.ENGLISH);
        return new ValidationError(code, List.of(monthName, String.valueOf(m.month().getYear())), code);
    }
}
