package org.mifos.cashflow.validation;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mifos.cashflow.model.CashFlowDetail;
import org.mifos.cashflow.model.CashFlowForm;
import org.mifos.cashflow.model.MonthlyCashFlowDetail;
import org.mifos.cashflow.model.ValidationError;
import org.mifos.cashflow.validation.CashFlowValidationService.Result;

class CashFlowValidationServiceTest {

    private static final String EXP = "CashFlowForm.monthlyCashFlows.expense";
    private static final String REV = "CashFlowForm.monthlyCashFlows.revenue";
    private static final String NOTES = "CashFlowForm.monthlyCashFlows.notes";
    private static final String CUM = "cashFlowForm.cumulativeCashFlow.should.be.greater.than.zero";
    private static final String CAP_EMPTY = "cashFlowForm.totalCapital.should.not.be.empty";
    private static final String CAP_ZERO = "cashFlowForm.totalCapital.should.be.greater.than.zero";
    private static final String LIAB_EMPTY = "cashFlowForm.totalLiability.should.not.be.empty";
    private static final String LIAB_NEG = "cashFlowForm.totalLiability.should.be.non.negative";
    private static final String RATIO = "cashFlowForm.indebtednessRatio.more.than.allowed";

    private final CashFlowValidationService service = new CashFlowValidationService();

    private static BigDecimal d(String s) {
        return s == null ? null : new BigDecimal(s);
    }

    private static MonthlyCashFlowDetail m(int year, int month, String rev, String exp, String notes) {
        return new MonthlyCashFlowDetail(LocalDateTime.of(year, month, 1, 1, 1, 1, 1_000_000), d(rev), d(exp), notes);
    }

    private static MonthlyCashFlowDetail may(String rev, String exp, String notes) {
        return m(2012, 5, rev, exp, notes);
    }

    private static CashFlowForm form(boolean capture, String loan, String ratio, String capital, String liability,
            MonthlyCashFlowDetail... months) {
        return new CashFlowForm(capture, d(loan), d(ratio),
                new CashFlowDetail(d(capital), d(liability), List.of(months)), null, null);
    }

    private static CashFlowForm months(MonthlyCashFlowDetail... months) {
        return form(false, null, null, null, null, months);
    }

    private static CashFlowForm ratioForm(String capital, String liability, String loan, String ratio) {
        return form(true, loan, ratio, capital, liability);
    }

    private static List<String> codes(Result r) {
        return r.errors().stream().map(ValidationError::code).toList();
    }

    @Test
    @DisplayName("TC-CF-011 累計 <= 0 的月份依序報錯")
    void cumulative() {
        Result r = service.validate(months(m(2012, 5, "12", "13", null), m(2012, 6, "120", "12", null),
                m(2012, 7, "1", "108", null)));
        assertThat(codes(r)).containsExactly(CUM, CUM);
        assertThat(r.errors().get(0).args()).containsExactly("May", "2012");
        assertThat(r.errors().get(1).args()).containsExactly("July", "2012");
        assertThat(r.totals()).isNull();
    }

    @Test
    @DisplayName("TC-CF-012 有逐月錯誤時跳過累計驗證")
    void skipCumulative() {
        Result r = service.validate(months(m(2012, 5, "12", "13", null), m(2012, 6, null, null, null),
                m(2012, 7, "1", "108", null)));
        assertThat(codes(r)).containsExactly(EXP, REV);
        assertThat(r.errors().get(0).args()).containsExactly("June", "2012");
    }

    @Test
    @DisplayName("TC-CF-013 各月份獨立處理")
    void monthsIndep() {
        Result r = service.validate(months(m(2012, 5, "100", "10", "n1"), m(2013, 5, "200", null, "n2")));
        assertThat(codes(r)).containsExactly(EXP);
        assertThat(r.errors().get(0).args()).containsExactly("May", "2013");
    }

    @Test
    @DisplayName("TC-CF-014 累計恰為 0 報錯，為 1 通過")
    void cumZero() {
        Result a = service.validate(months(may("100", "100", null)));
        assertThat(codes(a)).containsExactly(CUM);
        assertThat(a.errors().get(0).args()).containsExactly("May", "2012");
        assertThat(service.validate(months(may("101", "100", null))).errors()).isEmpty();
    }

    @Test
    @DisplayName("TC-CF-015 累計與輸入順序無關，錯誤依清單順序")
    void cumOrder() {
        Result r = service.validate(months(m(2013, 5, "1", "108", null), m(2012, 5, "12", "13", null),
                m(2012, 6, "120", "12", null)));
        assertThat(codes(r)).containsExactly(CUM, CUM);
        assertThat(r.errors().get(0).args()).containsExactly("May", "2013");
        assertThat(r.errors().get(1).args()).containsExactly("May", "2012");
    }

    @Test
    @DisplayName("TC-CF-016 支出先於收入的空值檢查")
    void nullOrder() {
        Result a = service.validate(months(may("100", null, null)));
        Result b = service.validate(months(may(null, "10", null)));
        Result c = service.validate(months(may(null, null, null)));
        assertThat(codes(a)).containsExactly(EXP);
        assertThat(codes(b)).containsExactly(REV);
        assertThat(codes(c)).containsExactly(EXP, REV);
        for (Result r : List.of(a, b, c)) {
            assertThat(r.errors()).allSatisfy(e -> assertThat(e.args()).containsExactly("May", "2012"));
        }
    }

    @Test
    @DisplayName("TC-CF-017 備註上限 300")
    void notesLimit() {
        assertThat(service.validate(months(may("100", "10", "a".repeat(300)))).errors()).isEmpty();
        assertThat(service.validate(months(may("100", "10", null))).errors()).isEmpty();
        assertThat(service.validate(months(may("100", "10", ""))).errors()).isEmpty();
        Result r = service.validate(months(may("100", "10", "a".repeat(301))));
        assertThat(codes(r)).containsExactly(NOTES);
        assertThat(r.errors().get(0).args()).containsExactly("May", "2012");
    }

    @Test
    @DisplayName("TC-CF-018 0 與負數通過，總計 995 / -10")
    void zeroNegOk() {
        Result r = service.validate(months(may("1000", "0", null), m(2012, 6, "-5", "-10", null)));
        assertThat(r.errors()).isEmpty();
        assertThat(r.totals().totalRevenues()).isEqualByComparingTo("995");
        assertThat(r.totals().totalExpenses()).isEqualByComparingTo("-10");
    }

    @Test
    @DisplayName("TC-CF-019 備註錯誤時不報累計")
    void notesSkip() {
        Result r = service.validate(months(may("0", "0", "a".repeat(301))));
        assertThat(codes(r)).containsExactly(NOTES);
    }

    @Test
    @DisplayName("TC-CF-020 資本負債有效時無錯誤")
    void validCapLiab() {
        assertThat(service.validate(form(true, null, "0", "123", "456")).errors()).isEmpty();
    }

    @Test
    @DisplayName("TC-CF-021 旗標 false 時不驗資本負債")
    void flagFalse() {
        assertThat(service.validate(form(false, null, null, null, null)).errors()).isEmpty();
    }

    @Test
    @DisplayName("TC-CF-022 總資本 0 報錯")
    void capZero() {
        Result r = service.validate(form(true, null, null, "0", "0"));
        assertThat(codes(r)).containsExactly(CAP_ZERO);
        assertThat(r.errors().get(0).args()).isEmpty();
    }

    @Test
    @DisplayName("TC-CF-023 資本與負債皆空")
    void capLiabNull() {
        Result r = service.validate(form(true, null, null, null, null));
        assertThat(codes(r)).containsExactly(CAP_EMPTY, LIAB_EMPTY);
        assertThat(r.errors()).allSatisfy(e -> assertThat(e.args()).isEmpty());
    }

    @Test
    @DisplayName("TC-CF-024 資本與負債為負")
    void capLiabNeg() {
        assertThat(codes(service.validate(form(true, null, null, "-23", "-1")))).containsExactly(CAP_ZERO, LIAB_NEG);
    }

    @Test
    @DisplayName("TC-CF-025 負債比 1005.00 >= 1000")
    void ratioOver() {
        Result r = service.validate(ratioForm("100", "5", "1000", "1000"));
        assertThat(codes(r)).containsExactly(RATIO);
        assertThat(r.errors().get(0).args()).containsExactly(1005.0, 1000.0);
    }

    @Test
    @DisplayName("TC-CF-026 無法整除的負債比不丟例外")
    void ratioUnterm() {
        Result r = service.validate(ratioForm("33", "5", "1000", "1000"));
        assertThat(codes(r)).containsExactly(RATIO);
        assertThat(r.errors().get(0).args()).containsExactly(3045.45, 1000.0);
    }

    @Test
    @DisplayName("TC-CF-027 負債比 100.50 < 1000 通過")
    void ratioUnder() {
        assertThat(service.validate(ratioForm("1000", "5", "1000", "1000")).errors()).isEmpty();
    }

    @Test
    @DisplayName("TC-CF-028 條件不成立時不驗負債比")
    void ratioSkipped() {
        List<CashFlowForm> rows = List.of(
                form(true, "123", null, "10", "10"),
                form(true, "123", "0", "10", "10"),
                form(true, null, "123", "10", "10"),
                form(false, "123", "123", "10", "10"),
                new CashFlowForm(true, d("123"), d("123"), null, null, null));
        for (CashFlowForm row : rows) {
            assertThat(codes(service.validate(row))).doesNotContain(RATIO);
        }
    }

    @Test
    @DisplayName("TC-CF-029 條件成立時驗負債比 1330.00")
    void ratioTriggered() {
        Result r = service.validate(ratioForm("10", "10", "123", "123"));
        assertThat(codes(r)).containsExactly(RATIO);
        assertThat(r.errors().get(0).args()).containsExactly(1330.0, 123.0);
    }

    @Test
    @DisplayName("TC-CF-030 負債比等於允許值也報錯")
    void ratioEqual() {
        Result r = service.validate(ratioForm("200", "100", "1000", "550"));
        assertThat(codes(r)).containsExactly(RATIO);
        assertThat(r.errors().get(0).args()).containsExactly(550.0, 550.0);
        assertThat(service.validate(ratioForm("200", "100", "1000", "550.01")).errors()).isEmpty();
    }

    @Test
    @DisplayName("TC-CF-031 負債比用 HALF_EVEN：0.625 → 0.62")
    void ratioHalfEven() {
        assertThat(service.validate(ratioForm("160", "0", "1", "0.625")).errors()).isEmpty();
    }

    @Test
    @DisplayName("TC-CF-032 總負債 0 通過")
    void liabZero() {
        assertThat(service.validate(ratioForm("1000", "0", "1000", "101")).errors()).isEmpty();
    }

    @Test
    @DisplayName("TC-CF-033 資本空/0 或負債空時略過負債比，不除以零")
    void ratioNoDiv0() {
        assertThat(codes(service.validate(ratioForm(null, "5", "1000", "1000")))).containsExactly(CAP_EMPTY);
        assertThat(codes(service.validate(ratioForm("0", "5", "1000", "1000")))).containsExactly(CAP_ZERO);
        assertThat(codes(service.validate(ratioForm("100", null, "1000", "1000")))).containsExactly(LIAB_EMPTY);
    }

    @Test
    @DisplayName("TC-CF-034 總計與有錯誤時無總計")
    void totals() {
        CashFlowForm f = months(m(2012, 5, "10", "20", null), m(2012, 6, "20", "26", null),
                m(2012, 7, "25", "30", null));
        CashFlowValidationService.Totals t = service.computeTotals(f);
        assertThat(t.totalExpenses()).isEqualByComparingTo("76");
        assertThat(t.totalRevenues()).isEqualByComparingTo("55");
        Result r = service.validate(f);
        assertThat(codes(r)).containsExactly(CUM, CUM, CUM);
        assertThat(r.totals()).isNull();
    }

    @Test
    @DisplayName("TC-CF-035 總計 300/120；空清單為 0")
    void totalsEmpty() {
        Result a = service.validate(months(m(2012, 5, "100", "40", null), m(2012, 6, "100", "40", null),
                m(2012, 7, "100", "40", null)));
        assertThat(a.errors()).isEmpty();
        assertThat(a.totals().totalRevenues()).isEqualByComparingTo("300");
        assertThat(a.totals().totalExpenses()).isEqualByComparingTo("120");
        Result b = service.validate(months());
        assertThat(b.errors()).isEmpty();
        assertThat(b.totals().totalRevenues()).isEqualByComparingTo("0");
        assertThat(b.totals().totalExpenses()).isEqualByComparingTo("0");
    }

    @Test
    @DisplayName("TC-CF-038 無明細時資本讀值為 0")
    void noDetail() {
        Result r = service.validate(new CashFlowForm(true, null, null, null, null, null));
        assertThat(codes(r)).containsExactly(CAP_ZERO);
    }

    @Test
    @DisplayName("TC-CF-051 錯誤產生順序")
    void order() {
        Result r = service.validate(form(true, null, null, "-1", null,
                may("100", null, "a".repeat(301)), m(2012, 6, null, "10", null)));
        assertThat(codes(r)).containsExactly(EXP, NOTES, REV, CAP_ZERO, LIAB_EMPTY);
    }

    @Test
    @DisplayName("TC-CF-052 已有累計錯誤時仍驗負債比")
    void ratioNotSkipped() {
        Result r = service.validate(form(true, "1000", "1000", "100", "5",
                may("100", "200", null), m(2012, 6, "150", "0", null)));
        assertThat(codes(r)).containsExactly(CUM, RATIO);
        assertThat(r.errors().get(0).args()).containsExactly("May", "2012");
        assertThat(r.errors().get(1).args()).containsExactly(1005.0, 1000.0);
    }

    @Test
    @DisplayName("TC-CF-054 月名不受預設語系影響")
    void monthLocale() {
        Locale original = Locale.getDefault();
        try {
            for (Locale locale : List.of(Locale.FRANCE, Locale.GERMANY)) {
                Locale.setDefault(locale);
                Result r = service.validate(months(may("100", null, null)));
                assertThat(r.errors().get(0).args()).containsExactly("May", "2012");
            }
        } finally {
            Locale.setDefault(original);
        }
    }
}
