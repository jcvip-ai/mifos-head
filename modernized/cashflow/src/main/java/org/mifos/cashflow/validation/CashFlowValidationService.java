package org.mifos.cashflow.validation;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.Month;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.mifos.cashflow.calc.CashFlowCalculator;
import org.mifos.cashflow.config.CashFlowProperties;
import org.mifos.cashflow.dto.CashFlowFormDto;
import org.mifos.cashflow.dto.MonthlyCashFlowItem;
import org.springframework.stereotype.Service;

@Service
public class CashFlowValidationService {

    private final CashFlowProperties properties;
    private final CashFlowCalculator calculator;

    public CashFlowValidationService(CashFlowProperties properties, CashFlowCalculator calculator) {
        this.properties = properties;
        this.calculator = calculator;
    }

    public ValidationResult validate(CashFlowFormDto form) {
        List<MonthlyCashFlowItem> months = form.monthlyCashFlows() == null ? List.of() : form.monthlyCashFlows();
        List<ValidationError> errors = new ArrayList<>();
        for (MonthlyCashFlowItem item : months) {
            validateMonth(item, errors);
        }
        if (errors.isEmpty()) {
            for (MonthlyCashFlowItem item : months) {
                BigDecimal cumulative = calculator.cumulativeCashFlow(months, item.dateTime());
                if (cumulative.compareTo(BigDecimal.ZERO) <= 0) {
                    errors.add(monthError("cashFlowForm.cumulativeCashFlow.should.be.greater.than.zero", item.dateTime()));
                }
            }
        }
        if (form.captureCapitalLiabilityInfo()) {
            validateCapital(form.totalCapital(), errors);
            validateLiability(form.totalLiability(), errors);
        }
        validateIndebtedness(form, errors);
        if (!errors.isEmpty()) {
            return new ValidationResult(errors, null, null);
        }
        ValidationResult totals = computeTotals(new CashFlowFormDto(months, form.totalCapital(), form.totalLiability(),
                form.captureCapitalLiabilityInfo(), form.loanAmount(), form.indebtednessRatio(), null, null));
        return new ValidationResult(errors, totals.totalExpenses(), totals.totalRevenues());
    }

    ValidationResult computeTotals(CashFlowFormDto form) {
        BigDecimal expenses = BigDecimal.ZERO;
        BigDecimal revenues = BigDecimal.ZERO;
        for (MonthlyCashFlowItem item : form.monthlyCashFlows()) {
            expenses = expenses.add(item.expenses());
            revenues = revenues.add(item.revenue());
        }
        return new ValidationResult(new ArrayList<>(), expenses, revenues);
    }

    private void validateMonth(MonthlyCashFlowItem item, List<ValidationError> errors) {
        if (item.expenses() == null) {
            errors.add(monthError("CashFlowForm.monthlyCashFlows.expense", item.dateTime()));
        }
        if (item.revenue() == null) {
            errors.add(monthError("CashFlowForm.monthlyCashFlows.revenue", item.dateTime()));
        }
        if (item.notes() != null && !item.notes().isEmpty() && item.notes().length() > properties.notesMaxLength()) {
            errors.add(monthError("CashFlowForm.monthlyCashFlows.notes", item.dateTime()));
        }
    }

    private void validateCapital(BigDecimal capital, List<ValidationError> errors) {
        if (capital == null) {
            errors.add(plain("cashFlowForm.totalCapital.should.not.be.empty"));
        } else if (capital.doubleValue() <= 0) {
            errors.add(plain("cashFlowForm.totalCapital.should.be.greater.than.zero"));
        }
    }

    private void validateLiability(BigDecimal liability, List<ValidationError> errors) {
        if (liability == null) {
            errors.add(plain("cashFlowForm.totalLiability.should.not.be.empty"));
        } else if (liability.doubleValue() < 0) {
            errors.add(plain("cashFlowForm.totalLiability.should.be.non.negative"));
        }
    }

    private void validateIndebtedness(CashFlowFormDto form, List<ValidationError> errors) {
        Double allowed = form.indebtednessRatio();
        BigDecimal capital = form.totalCapital();
        boolean applicable = form.captureCapitalLiabilityInfo() && allowed != null && allowed > 0
                && form.loanAmount() != null && capital != null && capital.compareTo(BigDecimal.ZERO) > 0
                && form.totalLiability() != null && form.monthlyCashFlows() != null;
        if (!applicable) {
            return;
        }
        Double calculated = calculator.indebtednessRatio(form.totalLiability(), form.loanAmount(), capital);
        if (calculated >= allowed) {
            errors.add(new ValidationError("cashFlowForm.indebtednessRatio.more.than.allowed",
                    List.of(calculated, allowed), "cashFlowForm.indebtednessRatio.more.than.allowed"));
        }
    }

    private static ValidationError plain(String code) {
        return new ValidationError(code, List.of(), code);
    }

    private static ValidationError monthError(String code, LocalDateTime dateTime) {
        String month = Month.of(dateTime.getMonthValue()).getDisplayName(TextStyle.FULL, Locale.ENGLISH);
        return new ValidationError(code, List.of(month, Integer.toString(dateTime.getYear())), code);
    }
}
