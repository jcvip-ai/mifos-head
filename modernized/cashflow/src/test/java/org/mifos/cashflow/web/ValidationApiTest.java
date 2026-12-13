package org.mifos.cashflow.web;

import static org.mifos.cashflow.web.TestJson.CAP0;
import static org.mifos.cashflow.web.TestJson.CAPE;
import static org.mifos.cashflow.web.TestJson.CUM;
import static org.mifos.cashflow.web.TestJson.IND;
import static org.mifos.cashflow.web.TestJson.LIABE;
import static org.mifos.cashflow.web.TestJson.LIABN;
import static org.mifos.cashflow.web.TestJson.N;
import static org.mifos.cashflow.web.TestJson.R;
import static org.mifos.cashflow.web.TestJson.X;
import static org.mifos.cashflow.web.TestJson.arr;
import static org.mifos.cashflow.web.TestJson.dec;
import static org.mifos.cashflow.web.TestJson.err;
import static org.mifos.cashflow.web.TestJson.expect422;
import static org.mifos.cashflow.web.TestJson.expectOk;
import static org.mifos.cashflow.web.TestJson.form;
import static org.mifos.cashflow.web.TestJson.m;
import static org.mifos.cashflow.web.TestJson.rep;

import java.util.Locale;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.test.web.servlet.result.MockMvcResultMatchers;

@SpringBootTest
@AutoConfigureMockMvc
class ValidationApiTest {
    private static final String B = m("2012-05", "100", "10");
    private static final String MAY = "May";
    private static final String Y = "2012";

    @Autowired
    MockMvc mvc;

    private ResultActions v(String json) throws Exception {
        return mvc.perform(MockMvcRequestBuilders.post("/api/cashflow/validate")
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private static String f(String flag, String months) {
        return form(flag, "null", "null", "null", "null", months);
    }

    private void totals(ResultActions r, String exp, String rev) throws Exception {
        r.andExpect(dec("$.totals.totalExpenses", exp)).andExpect(dec("$.totals.totalRevenues", rev));
    }

    static Stream<String> notesOk() {
        return Stream.of(null, "", rep("a", 300));
    }

    @ParameterizedTest
    @MethodSource("notesOk")
    @DisplayName("TC-CF-013 備註 null、空字串、300 單位皆通過")
    void notesBoundaryOk(String notes) throws Exception {
        totals(expectOk(v(f("false", arr(m("2012-05", "10", "5", notes))))), "5", "10");
    }

    @Test
    @DisplayName("TC-CF-014 備註 301 單位 → 422[N(May,2012)]")
    void notes301() throws Exception {
        expect422(v(f("false", arr(m("2012-05", "10", "5", rep("a", 301))))), err(N, MAY, Y));
    }

    @ParameterizedTest(name = "😀×{0}")
    @MethodSource("surrogateCases")
    @DisplayName("TC-CF-015 備註以 UTF-16 單位計：😀×150 通過、×151 報錯")
    void notesSurrogate(int count, boolean ok) throws Exception {
        ResultActions r = v(f("false", arr(m("2012-05", "10", "5", rep("😀", count)))));
        if (ok) {
            expectOk(r);
        } else {
            expect422(r, err(N, MAY, Y));
        }
    }

    static Stream<Arguments> surrogateCases() {
        return Stream.of(Arguments.of(150, true), Arguments.of(151, false));
    }

    static Stream<Arguments> missingCases() {
        return Stream.of(
                Arguments.of(m("2012-05", "10", "null"), new String[][] {err(X, MAY, Y)}),
                Arguments.of(m("2012-05", "null", "5"), new String[][] {err(R, MAY, Y)}),
                Arguments.of(m("2012-05", "null", "null"), new String[][] {err(X, MAY, Y), err(R, MAY, Y)}));
    }

    @ParameterizedTest
    @MethodSource("missingCases")
    @DisplayName("TC-CF-016 支出、收入為 null → 422（先支出後收入）")
    void missingExpenseRevenue(String month, String[][] expected) throws Exception {
        expect422(v(f("false", arr(month))), expected);
    }

    @Test
    @DisplayName("TC-CF-017 收入 0、支出 −10 通過，totals={−10,0}")
    void zeroNegative() throws Exception {
        totals(expectOk(v(f("false", arr(m("2012-05", "0", "-10"))))), "-10", "0");
    }

    @Test
    @DisplayName("TC-CF-018 資本 123、負債 456、ratio=0 → 200，totals={10,100}")
    void capitalLiabilityOk() throws Exception {
        totals(expectOk(v(form("true", "123", "456", "null", "0", arr(B)))), "10", "100");
    }

    @Test
    @DisplayName("TC-CF-019 旗標 false 不驗資本負債")
    void flagFalseSkips() throws Exception {
        expectOk(v(f("false", arr(B))));
    }

    @Test
    @DisplayName("TC-CF-020 資本 0、負債 0 → [CAP0]")
    void capitalZero() throws Exception {
        expect422(v(form("true", "0", "0", "null", "null", arr(B))), err(CAP0));
    }

    @Test
    @DisplayName("TC-CF-021 資本與負債皆 null → [CAPE, LIABE]")
    void bothNull() throws Exception {
        expect422(v(f("true", arr(B))), err(CAPE), err(LIABE));
    }

    @Test
    @DisplayName("TC-CF-022 資本 −23、負債 −1 → [CAP0, LIABN]")
    void bothNegative() throws Exception {
        expect422(v(form("true", "-23", "-1", "null", "null", arr(B))), err(CAP0), err(LIABN));
    }

    private ResultActions ind(String cap, String liab, String loan, String ratio) throws Exception {
        return v(form("true", cap, liab, loan, ratio, arr(B)));
    }

    @Test
    @DisplayName("TC-CF-023 負債比 1005.00 ≥ 1000 → [IND(1005.0,1000.0)]")
    void indebtedGe() throws Exception {
        expect422(ind("100", "5", "1000", "1000"), err(IND, "1005.0", "1000.0"));
    }

    @Test
    @DisplayName("TC-CF-024 資本 33 → [IND(3045.45,1000.0)]，不丟例外")
    void indebtedUnterminated() throws Exception {
        expect422(ind("33", "5", "1000", "1000"), err(IND, "3045.45", "1000.0"));
    }

    @Test
    @DisplayName("TC-CF-025 資本 1000 → 負債比 100.50 < 1000，通過")
    void indebtedLess() throws Exception {
        expectOk(ind("1000", "5", "1000", "1000"));
    }

    static Stream<Arguments> conditionCases() {
        String base = "true";
        return Stream.of(
                Arguments.of("a ratio=null", form(base, "10", "10", "123", "null", arr(B)), new String[0][]),
                Arguments.of("b ratio=0", form(base, "10", "10", "123", "0", arr(B)), new String[0][]),
                Arguments.of("c loan=null", form(base, "10", "10", "null", "123", arr(B)), new String[0][]),
                Arguments.of("e flag=false", form("false", "10", "10", "123", "123", arr(B)), new String[0][]),
                Arguments.of("d m=null", form(base, "10", "10", "123", "123", null), new String[][] {err(CAP0)}),
                Arguments.of("f 基底", form(base, "10", "10", "123", "123", arr(B)),
                        new String[][] {err(IND, "1330.0", "123.0")}));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("conditionCases")
    @DisplayName("TC-CF-026 負債比驗證條件")
    void indebtedConditions(String label, String body, String[][] expected) throws Exception {
        if (expected.length == 0) {
            expectOk(v(body));
        } else {
            expect422(v(body), expected);
        }
    }

    @ParameterizedTest(name = "loan={0}")
    @MethodSource("equalCases")
    @DisplayName("TC-CF-027 負債比等於允許值也報錯；99.00 < 100 通過")
    void indebtedEqualBoundary(String loan, boolean error) throws Exception {
        ResultActions r = ind("100", "5", loan, "100");
        if (error) {
            expect422(r, err(IND, "100.0", "100.0"));
        } else {
            expectOk(r);
        }
    }

    static Stream<Arguments> equalCases() {
        return Stream.of(Arguments.of("95", true), Arguments.of("94", false));
    }

    @Test
    @DisplayName("TC-CF-028 1001÷8=125.125 以 HALF_EVEN 得 125.12")
    void indebtedHalfEven() throws Exception {
        expect422(ind("8", "0.01", "10", "100"), err(IND, "125.12", "100.0"));
    }

    @Test
    @DisplayName("TC-CF-029 負債 0 通過")
    void liabilityZeroOk() throws Exception {
        expectOk(v(form("true", "100", "0", "null", "null", arr(B))));
    }

    @Test
    @DisplayName("TC-CF-030 資本 0 時只有 CAP0，無 IND、無除以零例外")
    void capitalZeroNoDivide() throws Exception {
        expect422(ind("0", "5", "1000", "1000"), err(CAP0));
    }

    @Test
    @DisplayName("TC-CF-031 累計 −1、107、0 → CUM(May)、CUM(July)")
    void cumulativeNegative() throws Exception {
        expect422(v(f("false", arr(m("2012-05", "12", "13"), m("2012-06", "120", "12"), m("2012-07", "1", "108")))),
                err(CUM, MAY, Y), err(CUM, "July", Y));
    }

    @Test
    @DisplayName("TC-CF-032 已有錯誤時略過累計")
    void skipCumulativeOnError() throws Exception {
        expect422(v(f("false", arr(m("2012-05", "10", "20"), m("2012-06", "null", "null"), m("2012-07", "100", "10")))),
                err(X, "June", Y), err(R, "June", Y));
    }

    @Test
    @DisplayName("TC-CF-033 totals={76,90}")
    void totalsComputed() throws Exception {
        totals(expectOk(v(f("false", arr(m("2012-05", "30", "20"), m("2012-06", "30", "25"), m("2012-07", "30", "31"))))),
                "76", "90");
    }

    @ParameterizedTest(name = "收入 {0}")
    @MethodSource("zeroBoundaryCases")
    @DisplayName("TC-CF-034 累計恰為 0 報錯；0.01 通過")
    void cumulativeZeroBoundary(String revenue, boolean error) throws Exception {
        ResultActions r = v(f("false", arr(m("2012-05", revenue, "10"))));
        if (error) {
            expect422(r, err(CUM, MAY, Y));
        } else {
            expectOk(r);
        }
    }

    static Stream<Arguments> zeroBoundaryCases() {
        return Stream.of(Arguments.of("10", true), Arguments.of("10.01", false));
    }

    @Test
    @DisplayName("TC-CF-035 亂序月份：錯誤依清單順序")
    void cumulativeUnordered() throws Exception {
        expect422(v(f("false", arr(m("2012-07", "1", "108"), m("2012-05", "12", "13"), m("2012-06", "120", "12")))),
                err(CUM, "July", Y), err(CUM, MAY, Y));
    }

    @Test
    @DisplayName("TC-CF-036 空清單 totals={0,0}")
    void emptyMonthsTotals() throws Exception {
        totals(expectOk(v(f("false", "[]"))), "0", "0");
    }

    @Test
    @DisplayName("TC-CF-037 累計不含 loanAmount")
    void cumulativeExcludesLoan() throws Exception {
        expect422(v(form("false", "null", "null", "1000", "null", arr(m("2012-05", "10", "20")))), err(CUM, MAY, Y));
    }

    @Test
    @DisplayName("TC-CF-059 無明細與空清單的資本處理")
    void noDetailOrEmpty() throws Exception {
        expect422(v("{\"captureCapitalLiabilityInfo\":true,\"totalCapital\":123,\"totalLiability\":456}"), err(CAP0));
        expect422(v("{\"captureCapitalLiabilityInfo\":true,\"monthlyCashFlows\":[]}"), err(CAPE), err(LIABE));
    }

    @Test
    @DisplayName("TC-CF-062 錯誤順序：逐月 → 負債比，累計略過")
    void errorOrder() throws Exception {
        String a301 = rep("a", 301);
        expect422(v(form("true", "100", "5", "1000", "1000",
                        arr(m("2012-05", "null", "null", a301), m("2012-06", "50", "null", a301)))),
                err(X, MAY, Y), err(R, MAY, Y), err(N, MAY, Y), err(X, "June", Y), err(N, "June", Y),
                err(IND, "1005.0", "1000.0"));
    }

    @Test
    @DisplayName("TC-CF-063 累計 → 資本 → 負債，cap=0 無 IND")
    void cumulativeThenCapital() throws Exception {
        expect422(v(form("true", "0", "-1", "1000", "1000", arr(m("2012-05", "10", "20")))),
                err(CUM, MAY, Y), err(CAP0), err(LIABN));
    }

    @Test
    @DisplayName("TC-CF-064 預設語系為 zh_TW 時 code 與 args 不變")
    void codeArgsUnderZhTw() throws Exception {
        Locale saved = Locale.getDefault();
        Locale.setDefault(Locale.TAIWAN);
        try {
            ResultActions r = v(f("false", arr(m("2012-05", "10", "null"))));
            expect422(r, err(X, MAY, Y));
            r.andExpect(MockMvcResultMatchers.jsonPath("$.errors[0].message").value("Please specify expense for May 2012."));
        } finally {
            Locale.setDefault(saved);
        }
    }

    static Stream<Arguments> absentKeyCases() {
        String d = "{\"month\":\"2012-05-01\"";
        return Stream.of(
                Arguments.of(d + ",\"expense\":5}", new String[][] {err(R, MAY, Y)}),
                Arguments.of(d + ",\"revenue\":10}", new String[][] {err(X, MAY, Y)}),
                Arguments.of(d + ",\"revenue\":10,\"expense\":5}", new String[0][]),
                Arguments.of(d + "}", new String[][] {err(X, MAY, Y), err(R, MAY, Y)}));
    }

    @ParameterizedTest
    @MethodSource("absentKeyCases")
    @DisplayName("TC-CF-066 key 缺席與 null 同樣走業務驗證")
    void absentKeys(String month, String[][] expected) throws Exception {
        ResultActions r = v(f("false", arr(month)));
        if (expected.length == 0) {
            totals(expectOk(r), "5", "10");
        } else {
            expect422(r, expected);
        }
    }
}
