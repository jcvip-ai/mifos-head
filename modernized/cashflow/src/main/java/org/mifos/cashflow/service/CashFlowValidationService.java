package org.mifos.cashflow.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import org.mifos.cashflow.config.CashFlowProperties;
import org.mifos.cashflow.model.CashFlowForm;
import org.mifos.cashflow.model.MonthlyCashFlowForm;
import org.mifos.cashflow.model.ValidationError;
import org.mifos.cashflow.model.ValidationResult;
import org.springframework.stereotype.Service;

/** 對應舊 CashFlowValidator（cashflow/.../ui/model/CashFlowValidator.java:36-47）。 */
@Service
public class CashFlowValidationService {

    static final String EMPTY_EXPENSE = "CashFlowForm.monthlyCashFlows.expense";
    static final String EMPTY_REVENUE = "CashFlowForm.monthlyCashFlows.revenue";
    static final String EMPTY_NOTES = "CashFlowForm.monthlyCashFlows.notes";
    static final String CUMULATIVE = "cashFlowForm.cumulativeCashFlow.should.be.greater.than.zero";
    static final String CAPITAL_ZERO = "cashFlowForm.totalCapital.should.be.greater.than.zero";
    static final String CAPITAL_EMPTY = "cashFlowForm.totalCapital.should.not.be.empty";
    static final String LIABILITY_EMPTY = "cashFlowForm.totalLiability.should.not.be.empty";
    static final String LIABILITY_NEGATIVE = "cashFlowForm.totalLiability.should.be.non.negative";
    static final String RATIO = "cashFlowForm.indebtednessRatio.more.than.allowed";
    static final int NOTES_LIMIT = 300;
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private final CashFlowProperties properties;

    public CashFlowValidationService(CashFlowProperties properties) {
        this.properties = properties;
    }

    public ValidationResult validate(CashFlowForm form) {
        List<ValidationError> errors = new ArrayList<>();
        for (MonthlyCashFlowForm m : form.getMonthlyCashFlows()) {
            if (m.expense() == null) {
                errors.add(monthError(EMPTY_EXPENSE, m, "Please specify expense for {0} {1}."));
            }
            if (m.revenue() == null) {
                errors.add(monthError(EMPTY_REVENUE, m, "Please specify revenue for {0} {1}."));
            }
            if (m.notes() != null && !m.notes().isEmpty() && m.notes().length() > NOTES_LIMIT) {
                errors.add(monthError(EMPTY_NOTES, m, "Notes should be less than 300 characters for {0} {1}."));
            }
        }
        if (errors.isEmpty()) {
            for (MonthlyCashFlowForm m : form.getMonthlyCashFlows()) {
                if (form.cumulativeCashFlow(m.month()).signum() <= 0) {
                    errors.add(new ValidationError(CUMULATIVE, List.of(),
                            "Cumulative cash flow for {0} {1} should be greater than zero."));
                }
            }
        }
        if (form.captureCapitalLiabilityInfo()) {
            validateCapital(form.getTotalCapital(), errors);
            validateLiability(form.getTotalLiability(), errors);
        }
        validateRatio(form, errors);
        if (errors.isEmpty()) {
            ValidationResult.Totals t = computeTotals(form);
            return new ValidationResult(errors, t.totalRevenues(), t.totalExpenses());
        }
        return new ValidationResult(errors, null, null);
    }

    /** 加總全部月份的 revenue、expense；不看錯誤狀態（BR2.11）。 */
    public ValidationResult.Totals computeTotals(CashFlowForm form) {
        BigDecimal revenues = BigDecimal.ZERO;
        BigDecimal expenses = BigDecimal.ZERO;
        for (MonthlyCashFlowForm m : form.getMonthlyCashFlows()) {
            expenses = expenses.add(m.expense());
            revenues = revenues.add(m.revenue());
        }
        return new ValidationResult.Totals(revenues, expenses);
    }

    private ValidationError monthError(String code, MonthlyCashFlowForm m, String defaultText) {
        return new ValidationError(code, List.of(m.monthName(), m.yearText()), defaultText);
    }

    private void validateCapital(BigDecimal capital, List<ValidationError> errors) {
        if (capital == null) {
            errors.add(new ValidationError(CAPITAL_EMPTY, List.of(), "Please specify the total capital."));
        } else if (capital.doubleValue() <= 0) {
            errors.add(new ValidationError(CAPITAL_ZERO, List.of(),
                    "Total Capital needs to be a value greater than zero."));
        }
    }

    private void validateLiability(BigDecimal liability, List<ValidationError> errors) {
        if (liability == null) {
            errors.add(new ValidationError(LIABILITY_EMPTY, List.of(), "Please specify the total liability."));
        } else if (liability.doubleValue() < 0) {
            errors.add(new ValidationError(LIABILITY_NEGATIVE, List.of(), "Total Liability needs to be non negative."));
        }
    }

    private void validateRatio(CashFlowForm form, List<ValidationError> errors) {
        if (!form.shouldValidateIndebtednessRate()) {
            return;
        }
        double calculated = form.getTotalLiability().add(form.loanAmount()).multiply(HUNDRED)
                .divide(form.getTotalCapital(), properties.getIndebtedness().getScale(),
                        properties.getIndebtedness().getRounding())
                .doubleValue();
        double allowed = form.indebtednessRatio().doubleValue();
        if (calculated >= allowed) {
            errors.add(new ValidationError(RATIO, List.of(calculated, allowed),
                    "Indebtedness rate of the client is {0} % which is greater than allowed value of {1} %."));
        }
    }
}
