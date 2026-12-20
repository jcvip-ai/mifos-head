package org.mifos.cashflow.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mifos.cashflow.dto.CashFlowFormDto;
import org.mifos.cashflow.dto.MonthlyCashFlowItem;

class CashFlowFormAssemblerTest {

    private final CashFlowFormAssembler assembler = new CashFlowFormAssembler();

    private MonthlyCashFlowItem item(int month, String revenue, String expenses) {
        return new MonthlyCashFlowItem(LocalDateTime.of(2012, month, 1, 1, 1, 1, 1_000_000),
                new BigDecimal(revenue), new BigDecimal(expenses), null, null);
    }

    @Test
    @DisplayName("TC-CF-027 (a) 月份表單 2 筆、順序同輸入；(b) 無明細：清單空、總資本=總負債=0；(c) 總資本、總負債為 null")
    void assembleFromDetail() {
        List<MonthlyCashFlowItem> items = List.of(item(5, "12", "13"), item(6, "120", "12"));

        CashFlowFormDto a = assembler.assemble(items, new BigDecimal("1"), new BigDecimal("2"), true, null, null);
        assertThat(a.monthlyCashFlows()).hasSize(2);
        assertThat(a.monthlyCashFlows().get(0).dateTime()).isEqualTo(items.get(0).dateTime());
        assertThat(a.monthlyCashFlows().get(0).revenue()).isEqualByComparingTo("12");
        assertThat(a.monthlyCashFlows().get(0).expenses()).isEqualByComparingTo("13");
        assertThat(a.monthlyCashFlows().get(1).dateTime()).isEqualTo(items.get(1).dateTime());
        assertThat(a.monthlyCashFlows().get(1).revenue()).isEqualByComparingTo("120");
        assertThat(a.monthlyCashFlows().get(1).expenses()).isEqualByComparingTo("12");

        CashFlowFormDto b = assembler.assemble(null, null, null, false, null, null);
        assertThat(b.monthlyCashFlows()).isEmpty();
        assertThat(b.totalCapital()).isEqualByComparingTo("0");
        assertThat(b.totalLiability()).isEqualByComparingTo("0");

        CashFlowFormDto c = assembler.assemble(items, null, null, false, null, null);
        assertThat(c.totalCapital()).isNull();
        assertThat(c.totalLiability()).isNull();
    }
}
