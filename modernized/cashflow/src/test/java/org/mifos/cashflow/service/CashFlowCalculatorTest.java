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

    private static MonthlyCashFlowItem item(int month, int revenue, int expense) {
        return new MonthlyCashFlowItem(LocalDate.of(2012, month, 1), BigDecimal.valueOf(revenue),
                BigDecimal.valueOf(expense), null);
    }

    @Test
    @DisplayName("TC-CF-034 totalExpenses＝76，totalRevenues＝55")
    @Tag("FR14") @Tag("BR-CF-015")
    void tc034() {
        CashFlowInput form = new CashFlowInput(false, null, null, null, null,
                List.of(item(1, 12, 12), item(2, 23, 34), item(3, 20, 30)));
        CashFlowTotals totals = new CashFlowCalculator().computeTotals(form);
        assertEquals(0, BigDecimal.valueOf(76).compareTo(totals.totalExpenses()));
        assertEquals(0, BigDecimal.valueOf(55).compareTo(totals.totalRevenues()));
    }
}
