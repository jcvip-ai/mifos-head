package org.mifos.cashflow.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.mifos.cashflow.model.CashFlowData;
import org.mifos.cashflow.model.CashFlowFormData;
import org.mifos.cashflow.model.MonthlyEntry;
import org.mifos.cashflow.model.ValidationError;
import org.mifos.cashflow.model.ValidationResult;
import org.springframework.stereotype.Service;

/** Legacy: cashflow/.../ui/model/CashFlowValidator.java:36-160 (order: BR7.2). */
@Service
public class CashFlowValidationService {

    private static final int MAX_NOTES = 300;
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    public ValidationResult validate(CashFlowFormData form) {
        CashFlowData detail = form.cashFlowDetail();
        List<ValidationError> errors = new ArrayList<>();
        for (MonthlyEntry e : detail.monthlyCashFlows()) {
            if (e.expense() == null) {
                errors.add(monthly(ValidationError.EXPENSE, e));
            }
            if (e.revenue() == null) {
                errors.add(monthly(ValidationError.REVENUE, e));
            }
            if (e.notes() != null && !e.notes().isEmpty() && e.notes().length() > MAX_NOTES) {
                errors.add(monthly(ValidationError.NOTES, e));
            }
        }
        if (errors.isEmpty()) {
            for (MonthlyEntry e : detail.monthlyCashFlows()) {
                if (detail.cumulativeAt(e.monthDate()).signum() <= 0) {
                    errors.add(monthly(ValidationError.CUMULATIVE, e));
                }
            }
        }
        if (form.captureCapitalLiabilityInfo()) {
            capitalAndLiability(detail, errors);
        }
        indebtedness(form, errors);
        if (!errors.isEmpty()) {
            return new ValidationResult(errors, null, null);
        }
        BigDecimal expenses = BigDecimal.ZERO;
        BigDecimal revenues = BigDecimal.ZERO;
        for (MonthlyEntry e : detail.monthlyCashFlows()) {
            expenses = expenses.add(e.expense());
            revenues = revenues.add(e.revenue());
        }
        return new ValidationResult(errors, revenues, expenses);
    }

    private static ValidationError monthly(String code, MonthlyEntry e) {
        LocalDate d = e.monthDate();
        return ValidationError.of(code, d.getMonth().getDisplayName(TextStyle.FULL, Locale.ENGLISH), String.valueOf(d.getYear()));
    }

    private static void capitalAndLiability(CashFlowData detail, List<ValidationError> errors) {
        BigDecimal capital = detail.totalCapital();
        if (capital == null) {
            errors.add(ValidationError.of(ValidationError.CAPITAL_EMPTY));
        } else if (capital.signum() <= 0) {
            errors.add(ValidationError.of(ValidationError.CAPITAL_POSITIVE));
        }
        BigDecimal liability = detail.totalLiability();
        if (liability == null) {
            errors.add(ValidationError.of(ValidationError.LIABILITY_EMPTY));
        } else if (liability.signum() < 0) {
            errors.add(ValidationError.of(ValidationError.LIABILITY_NON_NEGATIVE));
        }
    }

    private static void indebtedness(CashFlowFormData form, List<ValidationError> errors) {
        Double ratio = form.indebtednessRatio();
        CashFlowData detail = form.cashFlowDetail();
        if (!(form.captureCapitalLiabilityInfo() && ratio != null && ratio > 0 && form.loanAmount() != null
                && detail.shouldValidateIndebtednessRate())) {
            return;
        }
        double calculated = detail.totalLiability().add(BigDecimal.valueOf(form.loanAmount())).multiply(HUNDRED)
                .divide(detail.totalCapital(), 2, RoundingMode.HALF_EVEN).doubleValue();
        if (calculated >= ratio) {
            errors.add(ValidationError.of(ValidationError.RATIO, calculated, ratio));
        }
    }
}
