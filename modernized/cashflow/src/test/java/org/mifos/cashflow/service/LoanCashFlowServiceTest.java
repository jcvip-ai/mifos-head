package org.mifos.cashflow.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mifos.cashflow.model.CashFlowDetail;
import org.mifos.cashflow.model.CashFlowForm;
import org.mifos.cashflow.model.LoanAccountCashFlow;
import org.mifos.cashflow.model.LoanSetup;
import org.mifos.cashflow.model.MonthlyCashFlowDetail;

class LoanCashFlowServiceTest {

    private final LoanCashFlowService service = new LoanCashFlowService(new CashFlowService(null));

    private static BigDecimal d(String s) {
        return s == null ? null : new BigDecimal(s);
    }

    private static MonthlyCashFlowDetail m(int month, String rev, String exp) {
        return new MonthlyCashFlowDetail(LocalDateTime.of(2012, month, 1, 1, 1, 1, 1_000_000), d(rev), d(exp), null);
    }

    private static CashFlowForm formOf(MonthlyCashFlowDetail... months) {
        return new CashFlowForm(false, null, null, new CashFlowDetail(null, null, List.of(months)), null, null);
    }

    private static CashFlowForm loanForm() {
        return formOf(m(1, "300", "100"), m(2, "200", "50"), m(3, "400", "150"));
    }

    private void assertRevenues(List<LoanAccountCashFlow.Month> months, String... expected) {
        for (int i = 0; i < expected.length; i++) {
            assertThat(months.get(i).revenue()).isEqualByComparingTo(expected[i]);
        }
    }

    private void assertCumulative(List<LoanAccountCashFlow.Month> months, String... expected) {
        for (int i = 0; i < expected.length; i++) {
            assertThat(months.get(i).cumulativeCashFlow()).isEqualByComparingTo(expected[i]);
        }
    }

    @Test
    @DisplayName("TC-CF-039 準備表單：12 筆月份，參數帶回")
    void prepare() {
        CashFlowForm f = service.prepareCashFlowForm(2012, 1, 12, d("1000"), d("500"), true);
        List<MonthlyCashFlowDetail> months = f.cashFlowDetail().monthlyCashFlows();
        assertThat(months).hasSize(12);
        for (int i = 0; i < 12; i++) {
            assertThat(months.get(i).dateTime()).isEqualTo(LocalDateTime.of(2012, i + 1, 1, 1, 1, 1, 1_000_000));
            assertThat(months.get(i).revenue()).isNull();
            assertThat(months.get(i).expense()).isNull();
            assertThat(months.get(i).notes()).isNull();
        }
        assertThat(f.loanAmount()).isEqualByComparingTo("1000");
        assertThat(f.indebtednessRatio()).isEqualByComparingTo("500");
        assertThat(f.captureCapitalLiabilityInfo()).isTrue();
    }

    @Test
    @DisplayName("TC-CF-040 由放款設定取得表單：5 筆 2011-12 到 2012-04")
    void fromSetup() {
        CashFlowForm f = service.formFrom(new LoanSetup(LocalDate.of(2012, 1, 15), LocalDate.of(2012, 3, 15), true,
                d("1000"), d("500"), d("999")));
        CashFlowForm g = service.formFrom(new LoanSetup(LocalDate.of(2012, 1, 15), LocalDate.of(2012, 3, 15), true,
                d("1000"), d("500"), null));
        assertThat(f.cashFlowDetail().monthlyCashFlows()).extracting(MonthlyCashFlowDetail::dateTime).containsExactly(
                LocalDateTime.of(2011, 12, 1, 1, 1, 1, 1_000_000), LocalDateTime.of(2012, 1, 1, 1, 1, 1, 1_000_000),
                LocalDateTime.of(2012, 2, 1, 1, 1, 1, 1_000_000), LocalDateTime.of(2012, 3, 1, 1, 1, 1, 1_000_000),
                LocalDateTime.of(2012, 4, 1, 1, 1, 1, 1_000_000));
        assertThat(f.loanAmount()).isEqualByComparingTo("1000");
        assertThat(f.indebtednessRatio()).isEqualByComparingTo("500");
        assertThat(f.captureCapitalLiabilityInfo()).isTrue();
        assertThat(f).isEqualTo(g);
    }

    @Test
    @DisplayName("TC-CF-041 撥款月收入與累計加貸款額")
    void loanMonth() {
        CashFlowForm in = loanForm();
        List<LoanAccountCashFlow.Month> r = service.monthlyDetailsWithLoan(in, LocalDate.of(2012, 2, 10), 1000.0);
        assertRevenues(r, "300", "1200", "400");
        assertCumulative(r, "200", "1350", "1600");
        assertThat(r.get(1).expense()).isEqualByComparingTo("50");
        assertThat(in.cashFlowDetail().monthlyCashFlows().get(1).revenue()).isEqualByComparingTo("200");

        CashFlowForm nullRev = formOf(m(1, "300", "100"), m(2, null, "50"), m(3, "400", "150"));
        List<LoanAccountCashFlow.Month> r2 = service.monthlyDetailsWithLoan(nullRev, LocalDate.of(2012, 2, 10), 1000.0);
        assertThat(r2.get(1).revenue()).isEqualByComparingTo("1000");
    }

    @Test
    @DisplayName("TC-CF-042 不同撥款日的調整")
    void dateVariants() {
        List<LoanAccountCashFlow.Month> a = service.monthlyDetailsWithLoan(loanForm(), LocalDate.of(2011, 11, 15), 1000.0);
        assertRevenues(a, "300", "200", "400");
        assertCumulative(a, "1200", "1350", "1600");
        List<LoanAccountCashFlow.Month> b = service.monthlyDetailsWithLoan(loanForm(), LocalDate.of(2012, 6, 1), 1000.0);
        assertRevenues(b, "300", "200", "400");
        assertCumulative(b, "200", "350", "600");
        List<LoanAccountCashFlow.Month> c = service.monthlyDetailsWithLoan(loanForm(), LocalDate.of(2012, 1, 31), 1000.0);
        assertRevenues(c, "1300", "200", "400");
        assertCumulative(c, "1200", "1350", "1600");
    }

    @Test
    @DisplayName("TC-CF-043 轉放款用現金流：累計不含貸款額")
    void toLoanCf() {
        CashFlowDetail detail = new CashFlowDetail(d("123"), d("456"),
                List.of(m(5, "12", "13"), m(6, "120", "12"), m(7, "1", "108")));
        LoanAccountCashFlow r = service.toLoanAccountCashFlow(detail);
        assertCumulative(r.months(), "-1", "107", "0");
        assertThat(r.totalCapital()).isEqualByComparingTo("123");
        assertThat(r.totalLiability()).isEqualByComparingTo("456");
    }
}
