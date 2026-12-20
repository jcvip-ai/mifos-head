package org.mifos.cashflow.calc;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mifos.cashflow.config.CashFlowProperties;

class CashFlowCalculatorTest {

    private final CashFlowCalculator calculator = new CashFlowCalculator(new CashFlowProperties(1, 300, 2, 2));

    @Test
    @DisplayName("TC-CF-026 還款能力 = 1631.67（scale 2、HALF_UP）；總餘額 = −21")
    void repaymentCapacityAndBalance() {
        BigDecimal revenues = new BigDecimal("55");
        BigDecimal expenses = new BigDecimal("76");
        BigDecimal capacity = calculator.repaymentCapacity(revenues, expenses, new BigDecimal("1000"), new BigDecimal("60"));
        assertThat(capacity).isEqualByComparingTo("1631.67");
        assertThat(capacity.scale()).isEqualTo(2);
        assertThat(calculator.totalBalance(revenues, expenses)).isEqualByComparingTo("-21");
    }
}
