package org.mifos.cashflow.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mifos.cashflow.model.CashFlowInput;
import org.mifos.cashflow.model.CashFlowTotals;
import org.mifos.cashflow.model.MonthlyCashFlowItem;

class CashFlowCalculatorTest {
    private static MonthlyCashFlowItem item(int month, String revenue, String expense) {
        return new MonthlyCashFlowItem(LocalDate.of(2012, month, 1), new BigDecimal(revenue), new BigDecimal(expense),
                null);
    }

    @Test @Tag("FR14") @Tag("BR-CF-015")
    @DisplayName("TC-CF-034 compute total expense and total revenue for all monthly cash flows")
    void tc034() {
        CashFlowInput form = new CashFlowInput(false, null, null, null, null,
                List.of(item(1, "12", "12"), item(2, "23", "34"), item(3, "20", "30")));
        CashFlowTotals totals = new CashFlowCalculator().computeTotals(form);
        assertEquals(0, new BigDecimal("76").compareTo(totals.totalExpenses()));
        assertEquals(0, new BigDecimal("55").compareTo(totals.totalRevenues()));
    }
}
