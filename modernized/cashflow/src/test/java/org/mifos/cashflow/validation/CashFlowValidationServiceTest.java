package org.mifos.cashflow.validation;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mifos.cashflow.calc.CashFlowCalculator;
import org.mifos.cashflow.config.CashFlowProperties;
import org.mifos.cashflow.dto.CashFlowFormDto;
import org.mifos.cashflow.dto.MonthlyCashFlowItem;

class CashFlowValidationServiceTest {

    static final String EXPENSE = "CashFlowForm.monthlyCashFlows.expense";
    static final String REVENUE = "CashFlowForm.monthlyCashFlows.revenue";
    static final String NOTES = "CashFlowForm.monthlyCashFlows.notes";
    static final String CUMULATIVE = "cashFlowForm.cumulativeCashFlow.should.be.greater.than.zero";
    static final String CAP_EMPTY = "cashFlowForm.totalCapital.should.not.be.empty";
    static final String CAP_ZERO = "cashFlowForm.totalCapital.should.be.greater.than.zero";
    static final String LIAB_EMPTY = "cashFlowForm.totalLiability.should.not.be.empty";
    static final String LIAB_NEG = "cashFlowForm.totalLiability.should.be.non.negative";
    static final String RATIO = "cashFlowForm.indebtednessRatio.more.than.allowed";

    private final CashFlowProperties props = new CashFlowProperties(1, 300, 2, 2);
    private final CashFlowCalculator calculator = new CashFlowCalculator(props);
    private final CashFlowValidationService service = new CashFlowValidationService(props, calculator);

    static BigDecimal d(String v) {
        return v == null ? null : new BigDecimal(v);
    }

    static LocalDateTime at(int year, int month) {
        return LocalDateTime.of(year, month, 1, 1, 1, 1, 1_000_000);
    }

    static MonthlyCashFlowItem m(int month, String revenue, String expenses) {
        return new MonthlyCashFlowItem(at(2012, month), d(revenue), d(expenses), null, null);
    }

    static MonthlyCashFlowItem m(int month, String revenue, String expenses, String notes) {
        return new MonthlyCashFlowItem(at(2012, month), d(revenue), d(expenses), notes, null);
    }

    static CashFlowFormDto form(boolean capture, String capital, String liability, String loan, Double ratio,
                                MonthlyCashFlowItem... items) {
        return new CashFlowFormDto(new ArrayList<>(List.of(items)), d(capital), d(liability), capture, d(loan), ratio, null, null);
    }

    static CashFlowFormDto plain(MonthlyCashFlowItem... items) {
        return form(false, null, null, null, null, items);
    }

    static ValidationError err(String code, Object... args) {
        return new ValidationError(code, List.of(args), code);
    }

    private List<String> codes(ValidationResult r) {
        return r.errors().stream().map(ValidationError::code).toList();
    }

    @Test
    @DisplayName("TC-CF-006 errors 依序 = [expense(May,2012)、revenue(June,2012)]；無累計錯誤；totals 為 null")
    void nullExpenseAndRevenue() {
        ValidationResult r = service.validate(plain(m(5, "100", null), m(6, null, "10")));
        assertThat(r.errors()).containsExactly(err(EXPENSE, "May", "2012"), err(REVENUE, "June", "2012"));
        assertThat(r.totalExpenses()).isNull();
        assertThat(r.totalRevenues()).isNull();
    }

    @Test
    @DisplayName("TC-CF-007 300 字元 → 無 notes 錯誤；301 字元 → 恰一則 notes(May,2012)")
    void notesBoundary() {
        ValidationResult ok = service.validate(plain(m(5, "100", "10", "x".repeat(300))));
        assertThat(codes(ok)).doesNotContain(NOTES);
        ValidationResult bad = service.validate(plain(m(5, "100", "10", "x".repeat(301))));
        assertThat(bad.errors()).containsExactly(err(NOTES, "May", "2012"));
    }

    @Test
    @DisplayName("TC-CF-008 errors 依序 = [expense(May)、revenue(May)、notes(May)、expense(June)]")
    void monthlyErrorOrder() {
        ValidationResult r = service.validate(plain(m(5, null, null, "x".repeat(301)), m(6, "100", null)));
        assertThat(r.errors()).containsExactly(err(EXPENSE, "May", "2012"), err(REVENUE, "May", "2012"),
                err(NOTES, "May", "2012"), err(EXPENSE, "June", "2012"));
    }

    @Test
    @DisplayName("TC-CF-009 errors 為空；totalExpenses = −5；totalRevenues = 12345678901.1234")
    void zeroAndNegativeAccepted() {
        ValidationResult r = service.validate(plain(m(5, "0", "-5"), m(6, "12345678901.1234", "0")));
        assertThat(r.errors()).isEmpty();
        assertThat(r.totalExpenses()).isEqualByComparingTo("-5");
        assertThat(r.totalRevenues()).isEqualByComparingTo("12345678901.1234");
    }

    @Test
    @DisplayName("TC-CF-010 errors 依序 = [revenue(May,2012)、indebtednessRatio(1005.0, 1000.0)]；負債比步驟不因已有錯誤而跳過")
    void ratioNotSkipped() {
        ValidationResult r = service.validate(form(true, "100", "5", "1000", 1000.0, m(5, null, "10")));
        assertThat(r.errors()).containsExactly(err(REVENUE, "May", "2012"), err(RATIO, 1005.0, 1000.0));
    }

    @Test
    @DisplayName("TC-CF-011 (a)(b) 的 errors 皆為空")
    void capitalLiabilityOk() {
        assertThat(service.validate(form(true, "123", "456", null, 0.0)).errors()).isEmpty();
        assertThat(service.validate(form(false, null, null, null, null)).errors()).isEmpty();
    }

    @Test
    @DisplayName("TC-CF-012 恰一則 totalCapital.should.be.greater.than.zero")
    void totalCapitalZero() {
        ValidationResult r = service.validate(form(true, "0", "0", null, null));
        assertThat(r.errors()).containsExactly(err(CAP_ZERO));
    }

    @Test
    @DisplayName("TC-CF-013 totalCapital 與 totalLiability should.not.be.empty 各一則，共 2 則")
    void capitalLiabilityNull() {
        ValidationResult r = service.validate(form(true, null, null, null, null));
        assertThat(r.errors()).containsExactly(err(CAP_EMPTY), err(LIAB_EMPTY));
        assertThat(codes(r)).doesNotContain(CAP_ZERO, LIAB_NEG);
    }

    @Test
    @DisplayName("TC-CF-014 greater.than.zero 與 non.negative 各一則，共 2 則")
    void capitalLiabilityNegative() {
        ValidationResult r = service.validate(form(true, "-23", "-1", null, null));
        assertThat(r.errors()).containsExactly(err(CAP_ZERO), err(LIAB_NEG));
    }

    @Test
    @DisplayName("TC-CF-015 基準含 1 則 more.than.allowed(1330.0, 123.0)；其餘五種變化皆不含該代碼")
    void ratioPreconditions() {
        MonthlyCashFlowItem month = m(5, "100", "10");
        ValidationResult base = service.validate(form(true, "10", "10", "123", 123.0, month));
        assertThat(base.errors()).containsExactly(err(RATIO, 1330.0, 123.0));
        assertThat(codes(service.validate(form(true, "10", "10", "123", null, month)))).doesNotContain(RATIO);
        assertThat(codes(service.validate(form(true, "10", "10", "123", 0.0, month)))).doesNotContain(RATIO);
        assertThat(codes(service.validate(form(true, "10", "10", null, 123.0, month)))).doesNotContain(RATIO);
        assertThat(codes(service.validate(form(true, null, null, "123", 123.0, month)))).doesNotContain(RATIO);
        assertThat(codes(service.validate(form(false, "10", "10", "123", 123.0, month)))).doesNotContain(RATIO);
    }

    @Test
    @DisplayName("BR3.11 明細為 null 時不執行負債比驗證，也不當成空清單而報錯")
    void ratioSkippedWhenDetailsAbsent() {
        CashFlowFormDto noDetails = new CashFlowFormDto(null, new BigDecimal("10"), new BigDecimal("10"), true,
                new BigDecimal("123"), 123.0, null, null);
        ValidationResult r = service.validate(noDetails);
        assertThat(codes(r)).doesNotContain(RATIO);
        CashFlowFormDto emptyDetails = new CashFlowFormDto(List.of(), new BigDecimal("10"), new BigDecimal("10"), true,
                new BigDecimal("123"), 123.0, null, null);
        assertThat(service.validate(emptyDetails).errors()).containsExactly(err(RATIO, 1330.0, 123.0));
    }

    @Test
    @DisplayName("TC-CF-016 恰一則 more.than.allowed；args = (1005.0, 1000.0)")
    void ratioGreaterOrEqual() {
        ValidationResult r = service.validate(form(true, "100", "5", "1000", 1000.0));
        assertThat(r.errors()).hasSize(1);
        assertThat(r.errors().get(0).code()).isEqualTo(RATIO);
        assertThat(r.errors().get(0).args()).containsExactly(1005.0, 1000.0);
    }

    @Test
    @DisplayName("TC-CF-017 (a) 含 more.than.allowed(3045.45, 1000.0)，不丟例外；(b) 無任何訊息")
    void ratioRoundingNoException() {
        ValidationResult a = service.validate(form(true, "33", "5", "1000", 1000.0));
        assertThat(a.errors()).containsExactly(err(RATIO, 3045.45, 1000.0));
        ValidationResult b = service.validate(form(true, "1000", "5", "1000", 1000.0));
        assertThat(b.errors()).isEmpty();
    }

    @Test
    @DisplayName("TC-CF-018 (i) 100 → (100.0,100.0)、100.01 → 無錯誤；(ii) 3.12 → (3.12,3.12)、3.13 → 無錯誤")
    void ratioHalfEvenBoundary() {
        MonthlyCashFlowItem month = m(5, "100", "10");
        assertThat(service.validate(form(true, "100", "5", "95", 100.0, month)).errors())
                .containsExactly(err(RATIO, 100.0, 100.0));
        assertThat(service.validate(form(true, "100", "5", "95", 100.01, month)).errors()).isEmpty();
        assertThat(service.validate(form(true, "32", "0", "1", 3.12, month)).errors())
                .containsExactly(err(RATIO, 3.12, 3.12));
        assertThat(service.validate(form(true, "32", "0", "1", 3.13, month)).errors()).isEmpty();
    }

    @Test
    @DisplayName("TC-CF-019 0 → 無錯誤；−0.01 → 恰一則 totalLiability.should.be.non.negative")
    void liabilityBoundary() {
        assertThat(service.validate(form(true, "100", "0", null, null)).errors()).isEmpty();
        assertThat(service.validate(form(true, "100", "-0.01", null, null)).errors()).containsExactly(err(LIAB_NEG));
    }

    @Test
    @DisplayName("TC-CF-020 累計依序為 −1、107、0；errors 恰含 May 與 July 兩則累計錯誤；totals 為 null")
    void cumulativePositive() {
        List<MonthlyCashFlowItem> items = List.of(m(5, "12", "13"), m(6, "120", "12"), m(7, "1", "108"));
        assertThat(calculator.cumulativeCashFlow(items, at(2012, 5))).isEqualByComparingTo("-1");
        assertThat(calculator.cumulativeCashFlow(items, at(2012, 6))).isEqualByComparingTo("107");
        assertThat(calculator.cumulativeCashFlow(items, at(2012, 7))).isEqualByComparingTo("0");
        ValidationResult r = service.validate(plain(m(5, "12", "13"), m(6, "120", "12"), m(7, "1", "108")));
        assertThat(r.errors()).containsExactly(err(CUMULATIVE, "May", "2012"), err(CUMULATIVE, "July", "2012"));
        assertThat(r.totalExpenses()).isNull();
        assertThat(r.totalRevenues()).isNull();
    }

    @Test
    @DisplayName("TC-CF-021 (a) 累計 0 → 恰一則 cumulative(May,2012)；(b) 累計 0.01 → 無累計錯誤")
    void cumulativeZeroBoundary() {
        assertThat(service.validate(plain(m(5, "100", "100"))).errors()).containsExactly(err(CUMULATIVE, "May", "2012"));
        assertThat(codes(service.validate(plain(m(5, "100.01", "100"))))).doesNotContain(CUMULATIVE);
    }

    @Test
    @DisplayName("TC-CF-022 累計 May −1、June 107、July 0（不受位置影響）；errors 恰含 July 與 May 各一則累計錯誤")
    void cumulativeIgnoresOrder() {
        List<MonthlyCashFlowItem> items = List.of(m(7, "1", "108"), m(5, "12", "13"), m(6, "120", "12"));
        assertThat(calculator.cumulativeCashFlow(items, at(2012, 5))).isEqualByComparingTo("-1");
        assertThat(calculator.cumulativeCashFlow(items, at(2012, 6))).isEqualByComparingTo("107");
        assertThat(calculator.cumulativeCashFlow(items, at(2012, 7))).isEqualByComparingTo("0");
        ValidationResult r = service.validate(plain(items.toArray(new MonthlyCashFlowItem[0])));
        assertThat(r.errors()).hasSize(2);
        assertThat(r.errors()).containsExactlyInAnyOrder(err(CUMULATIVE, "July", "2012"), err(CUMULATIVE, "May", "2012"));
    }

    @Test
    @DisplayName("TC-CF-023 errors 含 expense(June,2012) 與 revenue(June,2012)；不含累計錯誤；不丟 NPE")
    void cumulativeSkipped() {
        ValidationResult r = service.validate(plain(m(6, null, null)));
        assertThat(r.errors()).containsExactly(err(EXPENSE, "June", "2012"), err(REVENUE, "June", "2012"));
        assertThat(codes(r)).doesNotContain(CUMULATIVE);
    }

    @Test
    @DisplayName("TC-CF-024 totalExpenses = 76；totalRevenues = 55")
    void totalsWhenNoError() {
        ValidationResult r = service.computeTotals(plain(m(5, "30", "10"), m(6, "20", "20"), m(7, "5", "46")));
        assertThat(r.totalExpenses()).isEqualByComparingTo("76");
        assertThat(r.totalRevenues()).isEqualByComparingTo("55");
    }

    @Test
    @DisplayName("TC-CF-025 (a) 無錯誤，totalExpenses = 60、totalRevenues = 240；(b) 末月累計錯誤一則，totals 皆為 null")
    void totalsNullWhenErrors() {
        ValidationResult a = service.validate(plain(m(5, "100", "10"), m(6, "80", "20"), m(7, "60", "30")));
        assertThat(a.errors()).isEmpty();
        assertThat(a.totalExpenses()).isEqualByComparingTo("60");
        assertThat(a.totalRevenues()).isEqualByComparingTo("240");
        ValidationResult b = service.validate(plain(m(5, "30", "10"), m(6, "20", "20"), m(7, "5", "46")));
        assertThat(b.errors()).containsExactly(err(CUMULATIVE, "July", "2012"));
        assertThat(b.totalExpenses()).isNull();
        assertThat(b.totalRevenues()).isNull();
    }

    @Test
    @DisplayName("TC-CF-038 九個代碼字串逐字相等（大寫 C 三個、小寫 c 六個）")
    void nineCodesVerbatim() {
        Set<String> seen = new java.util.HashSet<>();
        seen.addAll(codes(service.validate(plain(m(5, null, null, "x".repeat(301))))));
        seen.addAll(codes(service.validate(plain(m(5, "1", "2")))));
        seen.addAll(codes(service.validate(form(true, null, null, null, null))));
        seen.addAll(codes(service.validate(form(true, "-1", "-1", null, null))));
        seen.addAll(codes(service.validate(form(true, "100", "5", "1000", 1000.0))));
        assertThat(seen).containsExactlyInAnyOrder(
                "CashFlowForm.monthlyCashFlows.notes",
                "CashFlowForm.monthlyCashFlows.revenue",
                "CashFlowForm.monthlyCashFlows.expense",
                "cashFlowForm.cumulativeCashFlow.should.be.greater.than.zero",
                "cashFlowForm.totalCapital.should.not.be.empty",
                "cashFlowForm.totalCapital.should.be.greater.than.zero",
                "cashFlowForm.totalLiability.should.not.be.empty",
                "cashFlowForm.totalLiability.should.be.non.negative",
                "cashFlowForm.indebtednessRatio.more.than.allowed");
    }
}
