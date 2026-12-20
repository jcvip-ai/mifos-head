package org.mifos.cashflow.validation;

import static org.mifos.cashflow.validation.ErrorCodes.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.mifos.cashflow.model.CashFlowDetail;
import org.mifos.cashflow.model.CashFlowForm;
import org.mifos.cashflow.model.MonthlyCashFlowDetail;
import org.mifos.cashflow.model.ValidationError;
import org.springframework.stereotype.Service;

@Service
public class CashFlowValidationService {

    private static final int NOTES_LIMIT = 300;
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    public record Totals(BigDecimal totalRevenues, BigDecimal totalExpenses) {
    }

    public record Result(List<ValidationError> errors, Totals totals) {
    }

    public Result validate(CashFlowForm form) {
        CashFlowDetail detail = form.cashFlowDetail() == null
                ? new CashFlowDetail(null, null, null) : form.cashFlowDetail();
        List<MonthlyCashFlowDetail> months = detail.monthlyCashFlows();
        List<ValidationError> errors = new ArrayList<>();

        for (MonthlyCashFlowDetail month : months) {
            if (month.expense() == null) {
                errors.add(monthError(EMPTY_EXPENSE, month));
            }
            if (month.revenue() == null) {
                errors.add(monthError(EMPTY_REVENUE, month));
            }
            if (month.notes() != null && !month.notes().isEmpty() && month.notes().length() > NOTES_LIMIT) {
                errors.add(monthError(EMPTY_NOTES, month));
            }
        }
        if (errors.isEmpty()) {
            for (MonthlyCashFlowDetail month : months) {
                if (detail.cumulativeCashFlow(month).signum() <= 0) {
                    errors.add(monthError(CUMULATIVE_CASH_FLOW, month));
                }
            }
        }
        if (form.captureCapitalLiabilityInfo()) {
            validateCapital(form.totalCapital(), errors);
            validateLiability(form.totalLiability(), errors);
        }
        if (form.shouldValidateIndebtednessRate()) {
            BigDecimal calculated = form.totalLiability().add(form.loanAmount()).multiply(HUNDRED)
                    .divide(form.totalCapital(), 2, RoundingMode.HALF_EVEN);
            if (calculated.compareTo(form.indebtednessRatio()) >= 0) {
                errors.add(new ValidationError(INDEBTEDNESS_RATIO,
                        List.of(calculated.doubleValue(), form.indebtednessRatio().doubleValue())));
            }
        }
        return new Result(errors, errors.isEmpty() ? computeTotals(form) : null);
    }

    public Totals computeTotals(CashFlowForm form) {
        BigDecimal revenues = BigDecimal.ZERO;
        BigDecimal expenses = BigDecimal.ZERO;
        if (form.cashFlowDetail() != null) {
            for (MonthlyCashFlowDetail month : form.cashFlowDetail().monthlyCashFlows()) {
                expenses = expenses.add(month.expense() == null ? BigDecimal.ZERO : month.expense());
                revenues = revenues.add(month.revenue() == null ? BigDecimal.ZERO : month.revenue());
            }
        }
        return new Totals(revenues, expenses);
    }

    private void validateCapital(BigDecimal capital, List<ValidationError> errors) {
        if (capital == null) {
            errors.add(new ValidationError(TOTAL_CAPITAL_EMPTY, List.of()));
        } else if (capital.signum() <= 0) {
            errors.add(new ValidationError(TOTAL_CAPITAL_ZERO, List.of()));
        }
    }

    private void validateLiability(BigDecimal liability, List<ValidationError> errors) {
        if (liability == null) {
            errors.add(new ValidationError(TOTAL_LIABILITY_EMPTY, List.of()));
        } else if (liability.signum() < 0) {
            errors.add(new ValidationError(TOTAL_LIABILITY_NEGATIVE, List.of()));
        }
    }

    private ValidationError monthError(String code, MonthlyCashFlowDetail month) {
        LocalDateTime dt = month.dateTime();
        return new ValidationError(code,
                List.of(dt.getMonth().getDisplayName(TextStyle.FULL, Locale.ENGLISH), Integer.toString(dt.getYear())));
    }
}
