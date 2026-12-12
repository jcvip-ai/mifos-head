package org.mifos.cashflow.web;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import java.util.Locale;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@AutoConfigureMockMvc
class ValidationApiTest extends ApiTestSupport {

    private static final String B = m("2012-05", "100", "10");

    private ResultActions validate(String flag, String cap, String liab, String loan, String ratio, String months)
            throws Exception {
        return post("/api/cashflow/validate", obj("captureCapitalLiabilityInfo", flag, "totalCapital", cap,
                "totalLiability", liab, "loanAmount", loan, "indebtednessRatio", ratio, "monthlyCashFlows", months));
    }

    private ResultActions plain(String months) throws Exception {
        return validate("false", null, null, null, null, months);
    }

    private void totals(ResultActions r, String exp, String rev) throws Exception {
        assertNum(r, "$.totals.totalExpenses", exp);
        assertNum(r, "$.totals.totalRevenues", rev);
    }

    static Stream<String> notes300() {
        return Stream.of(null, "", "a".repeat(300));
    }

    @ParameterizedTest(name = "notes length case {index}")
    @MethodSource("notes300")
    @DisplayName("TC-CF-013 notes up to 300 UTF-16 units are accepted")
    void notesBoundaryOk(String notes) throws Exception {
        ResultActions r = plain(arr(m("2012-05", "10", "5", notes)));
        expectValid(r);
        totals(r, "5", "10");
    }

    @Test
    @DisplayName("TC-CF-014 notes of 301 characters -> notes error")
    void notes301() throws Exception {
        expect422(plain(arr(m("2012-05", "10", "5", "a".repeat(301)))), e(N, "May", "2012"));
    }

    @ParameterizedTest(name = "emoji x {0} -> {1}")
    @CsvSource({"150,200", "151,422"})
    @DisplayName("TC-CF-015 notes length counts UTF-16 units (surrogate pairs)")
    void notesSurrogate(int count, int status) throws Exception {
        ResultActions r = plain(arr(m("2012-05", "10", "5", "😀".repeat(count))));
        if (status == 200) {
            expectValid(r);
        } else {
            expect422(r, e(N, "May", "2012"));
        }
    }

    @Test
    @DisplayName("TC-CF-016 missing expense / revenue -> 422")
    void missingExpenseRevenue() throws Exception {
        expect422(plain(arr(m("2012-05", "10", null))), e(X, "May", "2012"));
        expect422(plain(arr(m("2012-05", null, "5"))), e(R, "May", "2012"));
        expect422(plain(arr(m("2012-05", null, null))), e(X, "May", "2012"), e(R, "May", "2012"));
    }

    @Test
    @DisplayName("TC-CF-017 zero revenue and negative expense pass")
    void zeroNegative() throws Exception {
        ResultActions r = plain(arr(m("2012-05", "0", "-10")));
        expectValid(r);
        totals(r, "-10", "0");
    }

    @Test
    @DisplayName("TC-CF-018 capital and liability ok")
    void capitalLiabilityOk() throws Exception {
        ResultActions r = validate("true", "123", "456", null, "0", arr(B));
        expectValid(r);
        totals(r, "10", "100");
    }

    @Test
    @DisplayName("TC-CF-019 flag false skips capital/liability checks")
    void flagFalseSkips() throws Exception {
        expectValid(validate("false", null, null, null, null, arr(B)));
    }

    @Test
    @DisplayName("TC-CF-020 capital zero -> CAP0 only")
    void capitalZero() throws Exception {
        expect422(validate("true", "0", "0", null, null, arr(B)), e(CAP0));
    }

    @Test
    @DisplayName("TC-CF-021 capital and liability null")
    void bothNull() throws Exception {
        expect422(validate("true", null, null, null, null, arr(B)), e(CAPE), e(LIABE));
    }

    @Test
    @DisplayName("TC-CF-022 capital and liability negative")
    void bothNegative() throws Exception {
        expect422(validate("true", "-23", "-1", null, null, arr(B)), e(CAP0), e(LIABN));
    }

    @Test
    @DisplayName("TC-CF-023 indebtedness ratio exceeded")
    void indebtedGe() throws Exception {
        expect422(validate("true", "100", "5", "1000", "1000", arr(B)), e(IND, "1005.0", "1000.0"));
    }

    @Test
    @DisplayName("TC-CF-024 non-terminating decimal division does not throw")
    void indebtedUnterminated() throws Exception {
        expect422(validate("true", "33", "5", "1000", "1000", arr(B)), e(IND, "3045.45", "1000.0"));
    }

    @Test
    @DisplayName("TC-CF-025 indebtedness below allowed passes")
    void indebtedLess() throws Exception {
        expectValid(validate("true", "1000", "5", "1000", "1000", arr(B)));
    }

    @Test
    @DisplayName("TC-CF-026 conditions under which the ratio is checked")
    void indebtedConditions() throws Exception {
        expectValid(validate("true", "10", "10", "123", null, arr(B)));
        expectValid(validate("true", "10", "10", "123", "0", arr(B)));
        expectValid(validate("true", "10", "10", null, "123", arr(B)));
        expectValid(validate("false", "10", "10", "123", "123", arr(B)));
        expect422(validate("true", "10", "10", "123", "123", null), e(CAP0));
        expect422(validate("true", "10", "10", "123", "123", arr(B)), e(IND, "1330.0", "123.0"));
    }

    @Test
    @DisplayName("TC-CF-027 equal computed and allowed ratio is an error")
    void indebtedEqualBoundary() throws Exception {
        expect422(validate("true", "100", "5", "95", "100", arr(B)), e(IND, "100.0", "100.0"));
        expectValid(validate("true", "100", "5", "94", "100", arr(B)));
    }

    @Test
    @DisplayName("TC-CF-028 indebtedness uses HALF_EVEN")
    void indebtedHalfEven() throws Exception {
        expect422(validate("true", "8", "0.01", "10", "100", arr(B)), e(IND, "125.12", "100.0"));
    }

    @Test
    @DisplayName("TC-CF-029 zero liability is accepted")
    void liabilityZeroOk() throws Exception {
        expectValid(validate("true", "100", "0", null, null, arr(B)));
    }

    @Test
    @DisplayName("TC-CF-030 zero capital never divides")
    void capitalZeroNoDivide() throws Exception {
        expect422(validate("true", "0", "5", "1000", "1000", arr(B)), e(CAP0));
    }

    @Test
    @DisplayName("TC-CF-031 negative cumulative cash flow months")
    void cumulativeNegative() throws Exception {
        expect422(plain(arr(m("2012-05", "12", "13"), m("2012-06", "120", "12"), m("2012-07", "1", "108"))),
                e(CUM, "May", "2012"), e(CUM, "July", "2012"));
    }

    @Test
    @DisplayName("TC-CF-032 cumulative skipped when other errors exist")
    void skipCumulativeOnError() throws Exception {
        expect422(plain(arr(m("2012-05", "10", "20"), m("2012-06", null, null), m("2012-07", "100", "10"))),
                e(X, "June", "2012"), e(R, "June", "2012"));
    }

    @Test
    @DisplayName("TC-CF-033 totals computed when valid")
    void totalsComputed() throws Exception {
        ResultActions r = plain(arr(m("2012-05", "30", "20"), m("2012-06", "30", "25"), m("2012-07", "30", "31")));
        expectValid(r);
        totals(r, "76", "90");
    }

    @Test
    @DisplayName("TC-CF-034 cumulative of exactly zero is an error")
    void cumulativeZeroBoundary() throws Exception {
        expect422(plain(arr(m("2012-05", "10", "10"))), e(CUM, "May", "2012"));
        expectValid(plain(arr(m("2012-05", "10.01", "10"))));
    }

    @Test
    @DisplayName("TC-CF-035 cumulative on unordered list")
    void cumulativeUnordered() throws Exception {
        expect422(plain(arr(m("2012-07", "1", "108"), m("2012-05", "12", "13"), m("2012-06", "120", "12"))),
                e(CUM, "July", "2012"), e(CUM, "May", "2012"));
    }

    @Test
    @DisplayName("TC-CF-036 empty month list gives zero totals")
    void emptyMonthsTotals() throws Exception {
        ResultActions r = plain("[]");
        expectValid(r);
        totals(r, "0", "0");
    }

    @Test
    @DisplayName("TC-CF-037 cumulative excludes the loan amount")
    void cumulativeExcludesLoan() throws Exception {
        expect422(validate("false", null, null, "1000", null, arr(m("2012-05", "10", "20"))), e(CUM, "May", "2012"));
    }

    @Test
    @DisplayName("TC-CF-059 no months vs empty months")
    void noDetailOrEmpty() throws Exception {
        expect422(validate("true", "123", "456", null, null, ABSENT), e(CAP0));
        expect422(validate("true", ABSENT, ABSENT, null, null, "[]"), e(CAPE), e(LIABE));
    }

    @Test
    @DisplayName("TC-CF-062 error order across months and ratio")
    void errorOrder() throws Exception {
        String a301 = "a".repeat(301);
        expect422(validate("true", "100", "5", "1000", "1000",
                        arr(m("2012-05", null, null, a301), m("2012-06", "50", null, a301))),
                e(X, "May", "2012"), e(R, "May", "2012"), e(N, "May", "2012"),
                e(X, "June", "2012"), e(N, "June", "2012"), e(IND, "1005.0", "1000.0"));
    }

    @Test
    @DisplayName("TC-CF-063 cumulative, then capital, then liability; no ratio")
    void cumulativeThenCapital() throws Exception {
        expect422(validate("true", "0", "-1", "1000", "1000", arr(m("2012-05", "10", "20"))),
                e(CUM, "May", "2012"), e(CAP0), e(LIABN));
    }

    @Test
    @DisplayName("TC-CF-064 code and args stay English under zh_TW default locale")
    void codeArgsUnderZhTw() throws Exception {
        Locale saved = Locale.getDefault();
        Locale.setDefault(Locale.TRADITIONAL_CHINESE);
        try {
            ResultActions r = plain(arr(m("2012-05", "10", null)));
            expect422(r, e(X, "May", "2012"));
            r.andExpect(jsonPath("$.errors[0].code").value("CashFlowForm.monthlyCashFlows.expense"));
            assertThat(read(r, "$.errors[0].message")).isEqualTo("Please specify expense for May 2012.");
        } finally {
            Locale.setDefault(saved);
        }
    }

    static Stream<Arguments> absentKeys() {
        return Stream.of(
                Arguments.of("{\"month\":\"2012-05-01\",\"expense\":5}", new String[] {e(R, "May", "2012")}),
                Arguments.of("{\"month\":\"2012-05-01\",\"revenue\":10}", new String[] {e(X, "May", "2012")}),
                Arguments.of("{\"month\":\"2012-05-01\",\"revenue\":10,\"expense\":5}", new String[0]),
                Arguments.of("{\"month\":\"2012-05-01\"}", new String[] {e(X, "May", "2012"), e(R, "May", "2012")}));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("absentKeys")
    @DisplayName("TC-CF-066 absent keys behave like null")
    void absentKeys(String month, String[] expected) throws Exception {
        ResultActions r = plain(arr(month));
        if (expected.length == 0) {
            expectValid(r);
            totals(r, "5", "10");
        } else {
            expect422(r, expected);
        }
    }
}
