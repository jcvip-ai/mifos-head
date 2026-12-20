package org.mifos.cashflow.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mifos.cashflow.calc.CashFlowCalculator;
import org.mifos.cashflow.config.CashFlowProperties;
import org.mifos.cashflow.dto.CashFlowFormDto;
import org.mifos.cashflow.dto.LoanAccountCashFlowDto;
import org.mifos.cashflow.dto.MonthlyCashFlowItem;

class LoanCashFlowServiceTest {

    private final CashFlowProperties props = new CashFlowProperties(1, 300, 2, 2);
    private final CashFlowCalculator calculator = new CashFlowCalculator(props);
    private final LoanCashFlowService service = new LoanCashFlowService(
            new CashFlowPeriodService(props), new CashFlowFormAssembler(), calculator);

    private static LocalDateTime at(int y, int m) {
        return LocalDateTime.of(y, m, 1, 1, 1, 1, 1_000_000);
    }

    private static MonthlyCashFlowItem item(int month, String revenue, String expenses, String cumulative) {
        return new MonthlyCashFlowItem(at(2012, month), revenue == null ? null : new BigDecimal(revenue),
                new BigDecimal(expenses), null, cumulative == null ? null : new BigDecimal(cumulative));
    }

    @Test
    @DisplayName("TC-CF-028 表單含 12 個空白月份，首筆 2012-01-01、末筆 2012-12-01（皆 01:01:01.001）；貸款額、比率、旗標原值帶入")
    void prepareForm() {
        CashFlowFormDto form = service.prepareForm(2012, 1, 12, new BigDecimal("1000"), 10.0, true);
        assertThat(form.monthlyCashFlows()).hasSize(12);
        assertThat(form.monthlyCashFlows().get(0).dateTime()).isEqualTo(at(2012, 1));
        assertThat(form.monthlyCashFlows().get(11).dateTime()).isEqualTo(at(2012, 12));
        assertThat(form.monthlyCashFlows()).allSatisfy(r -> {
            assertThat(r.revenue()).isNull();
            assertThat(r.expenses()).isNull();
        });
        assertThat(form.loanAmount()).isEqualByComparingTo("1000");
        assertThat(form.indebtednessRatio()).isEqualTo(10.0);
        assertThat(form.captureCapitalLiabilityInfo()).isTrue();
    }

    @Test
    @DisplayName("TC-CF-029 兩次都是 4 個月份 2009-11、2009-12、2010-01、2010-02；結果相同（不使用 repaymentCapacity）")
    void formFromDates() {
        LocalDate first = LocalDate.of(2009, 12, 31);
        LocalDate last = LocalDate.of(2010, 1, 7);
        CashFlowFormDto one = service.formFromDates(first, last, new BigDecimal("1000"), 10.0, true);
        CashFlowFormDto two = service.formFromDates(first, last, new BigDecimal("1000"), 10.0, true);
        assertThat(one.monthlyCashFlows()).extracting(MonthlyCashFlowItem::dateTime)
                .containsExactly(at(2009, 11), at(2009, 12), at(2010, 1), at(2010, 2));
        assertThat(two).isEqualTo(one);
        assertThat(one.loanAmount()).isEqualByComparingTo("1000");
        assertThat(one.indebtednessRatio()).isEqualTo(10.0);
        assertThat(one.captureCapitalLiabilityInfo()).isTrue();
    }

    @Test
    @DisplayName("TC-CF-030 2 月收入 50、累計 40；3 月收入 1100、累計 1130；4 月收入 20、累計 1000；支出不變；輸入未被修改；3 月原收入 null → 1000")
    void adjustForLoan() {
        List<MonthlyCashFlowItem> input = List.of(item(2, "50", "10", "40"), item(3, "100", "10", "130"),
                item(4, "20", "10", null));
        List<MonthlyCashFlowItem> snapshot = List.copyOf(input);
        LocalDate disbursement = LocalDate.of(2012, 3, 15);

        List<MonthlyCashFlowItem> out = service.adjustForLoan(input, disbursement, new BigDecimal("1000"));
        assertThat(out.get(0).revenue()).isEqualByComparingTo("50");
        assertThat(out.get(0).cumulativeCashFlow()).isEqualByComparingTo("40");
        assertThat(out.get(1).revenue()).isEqualByComparingTo("1100");
        assertThat(out.get(1).cumulativeCashFlow()).isEqualByComparingTo("1130");
        assertThat(out.get(2).revenue()).isEqualByComparingTo("20");
        assertThat(out.get(2).cumulativeCashFlow()).isEqualByComparingTo("1000");
        for (int i = 0; i < 3; i++) {
            assertThat(out.get(i).expenses()).isEqualByComparingTo("10");
            assertThat(out.get(i).dateTime()).isEqualTo(input.get(i).dateTime());
        }
        assertThat(input).isEqualTo(snapshot);

        List<MonthlyCashFlowItem> withNull = List.of(item(3, null, "10", "130"));
        assertThat(service.adjustForLoan(withNull, disbursement, new BigDecimal("1000")).get(0).revenue())
                .isEqualByComparingTo("1000");
    }

    @Test
    @DisplayName("TC-CF-031 月份累計為 90、120（不含貸款額）；總資本 500、總負債 20")
    void toLoanAccountCashFlow() {
        List<MonthlyCashFlowItem> input = List.of(item(5, "100", "10", null), item(6, "50", "20", null));
        LoanAccountCashFlowDto dto = service.toLoanAccountCashFlow(input, new BigDecimal("500"), new BigDecimal("20"));
        assertThat(dto.monthlyCashFlows()).hasSize(2);
        assertThat(dto.monthlyCashFlows().get(0).cumulativeCashFlow()).isEqualByComparingTo("90");
        assertThat(dto.monthlyCashFlows().get(1).cumulativeCashFlow()).isEqualByComparingTo("120");
        assertThat(dto.monthlyCashFlows().get(0).dateTime()).isEqualTo(at(2012, 5));
        assertThat(dto.totalCapital()).isEqualByComparingTo("500");
        assertThat(dto.totalLiability()).isEqualByComparingTo("20");
    }
}
