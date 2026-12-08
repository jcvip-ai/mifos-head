package org.mifos.cashflow.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.mifos.cashflow.model.CashFlowInput;
import org.mifos.cashflow.model.MonthlyCashFlowItem;
import org.mifos.cashflow.model.ValidationError;
import org.springframework.stereotype.Service;

@Service
public class CashFlowValidationService {
    public static final String EXPENSE = "CashFlowForm.monthlyCashFlows.expense";
    public static final String REVENUE = "CashFlowForm.monthlyCashFlows.revenue";
    public static final String NOTES = "CashFlowForm.monthlyCashFlows.notes";
    public static final String CUMULATIVE = "cashFlowForm.cumulativeCashFlow.should.be.greater.than.zero";
    public static final String CAPITAL_EMPTY = "cashFlowForm.totalCapital.should.not.be.empty";
    public static final String CAPITAL_ZERO = "cashFlowForm.totalCapital.should.be.greater.than.zero";
    public static final String LIABILITY_EMPTY = "cashFlowForm.totalLiability.should.not.be.empty";
    public static final String LIABILITY_NEGATIVE = "cashFlowForm.totalLiability.should.be.non.negative";
    public static final String INDEBTEDNESS = "cashFlowForm.indebtednessRatio.more.than.allowed";
    /** 舊 CashFlowConstants.java:28 / CashFlowValidator.java:145。 */
    private static final int MAX_NOTES = 300;

    private final CashFlowCalculator calculator;

    public CashFlowValidationService(CashFlowCalculator calculator) {
        this.calculator = calculator;
    }

    public List<ValidationError> validate(CashFlowInput input) {
        List<ValidationError> errors = new ArrayList<>();
        List<MonthlyCashFlowItem> months = input.months() == null ? List.of() : input.months();
        for (MonthlyCashFlowItem m : months) {
            if (m.expense() == null) {
                add(errors, EXPENSE, monthArgs(m.month()));
            }
            if (m.revenue() == null) {
                add(errors, REVENUE, monthArgs(m.month()));
            }
            if (m.notes() != null && !m.notes().isEmpty() && m.notes().length() > MAX_NOTES) {
                add(errors, NOTES, monthArgs(m.month()));
            }
        }
        if (errors.isEmpty()) {
            for (MonthlyCashFlowItem m : months) {
                if (calculator.cumulativeCashFlow(months, m.month()).compareTo(BigDecimal.ZERO) <= 0) {
                    add(errors, CUMULATIVE, monthArgs(m.month()));
                }
            }
        }
        BigDecimal capital = input.effectiveCapital();
        BigDecimal liability = input.effectiveLiability();
        if (input.captureCapitalLiabilityInfo()) {
            if (capital == null) {
                add(errors, CAPITAL_EMPTY, List.of());
            } else if (capital.doubleValue() <= 0) {
                add(errors, CAPITAL_ZERO, List.of());
            }
            if (liability == null) {
                add(errors, LIABILITY_EMPTY, List.of());
            } else if (liability.doubleValue() < 0) {
                add(errors, LIABILITY_NEGATIVE, List.of());
            }
        }
        validateIndebtedness(errors, input, capital, liability);
        return errors;
    }

    private void validateIndebtedness(List<ValidationError> errors, CashFlowInput in, BigDecimal capital,
                                      BigDecimal liability) {
        Double allowed = in.indebtednessRatio();
        boolean applicable = in.captureCapitalLiabilityInfo() && allowed != null && allowed > 0
                && in.loanAmount() != null && in.months() != null
                && capital != null && capital.doubleValue() > 0 && liability != null;
        if (!applicable) {
            return;
        }
        double calculated = calculator.indebtednessRate(liability, in.loanAmount(), capital).doubleValue();
        if (calculated >= allowed) {
            add(errors, INDEBTEDNESS, List.of(String.valueOf(calculated), String.valueOf(allowed)));
        }
    }

    private static List<String> monthArgs(LocalDate month) {
        return List.of(month.getMonth().getDisplayName(TextStyle.FULL, Locale.ENGLISH),
                String.valueOf(month.getYear()));
    }

    private static void add(List<ValidationError> errors, String code, List<String> args) {
        errors.add(new ValidationError(code, args, code));
    }
}
