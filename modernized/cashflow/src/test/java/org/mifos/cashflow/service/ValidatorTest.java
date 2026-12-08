package org.mifos.cashflow.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mifos.cashflow.config.CashFlowProperties;
import org.mifos.cashflow.model.CashFlowForm;
import org.mifos.cashflow.model.MonthlyCashFlowForm;
import org.mifos.cashflow.model.ValidationResult;

class ValidatorTest {

    private static MonthlyCashFlowForm m(int month, String revenue, String expense) {
        return new MonthlyCashFlowForm(LocalDate.of(2012, month, 1), new BigDecimal(revenue), new BigDecimal(expense), null);
    }

    @Test
    @DisplayName("TC-CF-033 computeTotals 加總全部月份")
    void tc033() {
        CashFlowForm form = new CashFlowForm(List.of(m(1, "12", "12"), m(2, "23", "34"), m(3, "20", "30")),
                false, null, null, null, null);
        ValidationResult.Totals totals = new CashFlowValidationService(new CashFlowProperties()).computeTotals(form);
        assertThat(totals.totalExpenses()).isEqualByComparingTo("76");
        assertThat(totals.totalRevenues()).isEqualByComparingTo("55");
    }
}
