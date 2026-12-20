package org.mifos.cashflow.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CashFlowFormTest {

    private static CashFlowForm form(String revenues, String expenses, String loan) {
        return new CashFlowForm(false, new BigDecimal(loan), null, null, new BigDecimal(revenues),
                new BigDecimal(expenses));
    }

    @Test
    @DisplayName("TC-CF-036 還款能力 1631.67")
    void repayment() {
        assertThat(form("55", "76", "1000").computeRepaymentCapacity(new BigDecimal("60")))
                .isEqualTo(new BigDecimal("1631.67"));
    }

    @Test
    @DisplayName("TC-CF-037 還款能力 HALF_UP 0.63；總餘額 -21")
    void repayRound() {
        assertThat(form("1", "0", "0").computeRepaymentCapacity(new BigDecimal("160")))
                .isEqualTo(new BigDecimal("0.63"));
        assertThat(form("55", "76", "0").totalBalance()).isEqualByComparingTo("-21");
    }
}
