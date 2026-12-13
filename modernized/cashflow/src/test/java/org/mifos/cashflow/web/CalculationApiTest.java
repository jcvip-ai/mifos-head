package org.mifos.cashflow.web;

import static org.mifos.cashflow.web.TestJson.arr;
import static org.mifos.cashflow.web.TestJson.dec;
import static org.mifos.cashflow.web.TestJson.expect400;
import static org.mifos.cashflow.web.TestJson.isNull;
import static org.mifos.cashflow.web.TestJson.m;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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

@SpringBootTest
@AutoConfigureMockMvc
class CalculationApiTest {
    @Autowired
    MockMvc mvc;

    private ResultActions post(String path, String json) throws Exception {
        return mvc.perform(MockMvcRequestBuilders.post("/api/cashflow/" + path)
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private static String e9(String rev, String exp, String loan, String inst) {
        return "{\"totalRevenues\":" + rev + ",\"totalExpenses\":" + exp + ",\"loanAmount\":" + loan
                + ",\"totalInstallmentAmount\":" + inst + "}";
    }

    private static String e7(String disb, String loan, String months) {
        return "{\"disbursementDate\":\"" + disb + "\",\"loanAmount\":" + loan
                + (months == null ? "" : ",\"monthlyCashFlows\":" + months) + "}";
    }

    private static String e8(String cap, String liab, String months) {
        return "{\"totalCapital\":" + cap + ",\"totalLiability\":" + liab
                + (months == null ? "" : ",\"monthlyCashFlows\":" + months) + "}";
    }

    private void line(ResultActions r, int i, String month, String rev, String exp, String cum) throws Exception {
        String p = "$.monthlyCashFlows[" + i + "]";
        r.andExpect(jsonPath(p + ".month").value(month)).andExpect(dec(p + ".revenue", rev))
                .andExpect(dec(p + ".expense", exp)).andExpect(dec(p + ".cumulativeCashFlow", cum));
    }

    @Test
    @DisplayName("TC-CF-038 還款能力 (55−76+1000)×100÷60 = 1631.67")
    void repaymentCapacity() throws Exception {
        post("repayment-capacity", e9("55", "76", "1000", "60")).andExpect(status().isOk())
                .andExpect(dec("$.repaymentCapacity", "1631.67"));
    }

    @Test
    @DisplayName("TC-CF-039 還款能力 1001÷8=125.125 以 HALF_UP 得 125.13")
    void repaymentHalfUp() throws Exception {
        post("repayment-capacity", e9("10.01", "0", "0", "8")).andExpect(status().isOk())
                .andExpect(dec("$.repaymentCapacity", "125.13"));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("repaymentInvalid")
    @DisplayName("TC-CF-040 還款能力：除數 0 或輸入為 null → 400")
    void repaymentInvalid(String label, String body) throws Exception {
        expect400(post("repayment-capacity", body));
    }

    static Stream<Arguments> repaymentInvalid() {
        return Stream.of(Arguments.of("a installment=0", e9("55", "76", "1000", "0")),
                Arguments.of("b expenses=null", e9("55", "null", "1000", "60")),
                Arguments.of("c loan=null", e9("55", "76", "null", "60")));
    }

    @Test
    @DisplayName("TC-CF-041 總餘額 55−76=−21；缺值 → 400")
    void totalBalance() throws Exception {
        post("total-balance", "{\"totalRevenues\":55,\"totalExpenses\":76}").andExpect(status().isOk())
                .andExpect(dec("$.totalBalance", "-21"));
        expect400(post("total-balance", "{\"totalRevenues\":55,\"totalExpenses\":null}"));
    }

    @Test
    @DisplayName("TC-CF-042 撥款月 revenue null → loanAmount；累計加貸款額")
    void disbursementMonth() throws Exception {
        ResultActions r = post("monthly-details", e7("2012-02-15", "1000",
                arr(m("2012-01", "100", "30"), m("2012-02", "null", "50"), m("2012-03", "20", "10")))).andExpect(status().isOk());
        r.andExpect(jsonPath("$.monthlyCashFlows.length()").value(3));
        line(r, 0, "2012-01-01", "100", "30", "70");
        line(r, 1, "2012-02-01", "1000", "50", "1020");
        line(r, 2, "2012-03-01", "20", "10", "1030");
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("crossMonth")
    @DisplayName("TC-CF-043 撥款日跨月：以年月比較")
    void disbursementCrossMonth(String disb, String first, String second) throws Exception {
        ResultActions r = post("monthly-details", e7(disb, "1000",
                arr(m(first, "10", "5"), m(second, "20", "10")))).andExpect(status().isOk());
        line(r, 0, first + "-01", "1010", "5", "1005");
        line(r, 1, second + "-01", "20", "10", "1015");
    }

    static Stream<Arguments> crossMonth() {
        return Stream.of(Arguments.of("2012-02-29", "2012-02", "2012-03"),
                Arguments.of("2012-01-31", "2012-01", "2012-02"));
    }

    @Test
    @DisplayName("TC-CF-044 loanAmount 1000.10 → 1000.1")
    void loanDecimal() throws Exception {
        ResultActions r = post("monthly-details", e7("2012-02-10", "1000.10", arr(m("2012-02", "20.25", "5"))))
                .andExpect(status().isOk());
        line(r, 0, "2012-02-01", "1020.35", "5", "1015.35");
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("disbursementNulls")
    @DisplayName("TC-CF-045 撥款月以外 revenue null、任何月 expense null → 400")
    void disbursementNulls(String label, String months) throws Exception {
        expect400(post("monthly-details", e7("2012-02-15", "1000", months)));
    }

    static Stream<Arguments> disbursementNulls() {
        return Stream.of(Arguments.of("a", arr(m("2012-01", "null", "30"), m("2012-02", "10", "5"))),
                Arguments.of("b", arr(m("2012-02", "10", "null"))));
    }

    @Test
    @DisplayName("TC-CF-046 loanAmount null：撥款年月之後有月份 → 400；全早於撥款月 → 200")
    void loanNull() throws Exception {
        expect400(post("monthly-details", e7("2012-02-15", "null", arr(m("2012-03", "20", "10")))));
        ResultActions r = post("monthly-details", e7("2012-02-15", "null", arr(m("2012-01", "10", "5"))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.monthlyCashFlows.length()").value(1));
        line(r, 0, "2012-01-01", "10", "5", "5");
    }

    @Test
    @DisplayName("TC-CF-047 轉換：累計 −1、107、0，附總額")
    void transform() throws Exception {
        ResultActions r = post("loan-account-cash-flow", e8("123", "456",
                arr(m("2012-05", "12", "13"), m("2012-06", "120", "12"), m("2012-07", "1", "108")))).andExpect(status().isOk());
        line(r, 0, "2012-05-01", "12", "13", "-1");
        line(r, 1, "2012-06-01", "120", "12", "107");
        line(r, 2, "2012-07-01", "1", "108", "0");
        r.andExpect(dec("$.totalCapital", "123")).andExpect(dec("$.totalLiability", "456"));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("transformNulls")
    @DisplayName("TC-CF-048 轉換：revenue 或 expense 為 null → 400")
    void transformNulls(String label, String months) throws Exception {
        expect400(post("loan-account-cash-flow", e8("123", "456", months)));
    }

    static Stream<Arguments> transformNulls() {
        return Stream.of(Arguments.of("a", arr(m("2012-05", "null", "13"))), Arguments.of("b", arr(m("2012-05", "12", "null"))));
    }

    @Test
    @DisplayName("TC-CF-056 轉換維持請求順序")
    void orderKept() throws Exception {
        ResultActions r = post("loan-account-cash-flow", e8("null", "null", arr(m("2012-06", "5", "1"), m("2012-05", "10", "2"))))
                .andExpect(status().isOk());
        line(r, 0, "2012-06-01", "5", "1", "12");
        line(r, 1, "2012-05-01", "10", "2", "8");
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("noDetail")
    @DisplayName("TC-CF-058 無明細時總額視為 0；空清單取請求值")
    void noDetailTotals(String label, String body, String cap, String liab) throws Exception {
        ResultActions r = post("loan-account-cash-flow", body).andExpect(status().isOk())
                .andExpect(jsonPath("$.monthlyCashFlows.length()").value(0));
        if (cap == null) {
            r.andExpect(isNull("$.totalCapital"));
        } else {
            r.andExpect(dec("$.totalCapital", cap));
        }
        if (liab == null) {
            r.andExpect(isNull("$.totalLiability"));
        } else {
            r.andExpect(dec("$.totalLiability", liab));
        }
    }

    static Stream<Arguments> noDetail() {
        return Stream.of(Arguments.of("a 缺席", e8("123", "456", null), "0", "0"),
                Arguments.of("b null", e8("123", "456", "null"), "0", "0"),
                Arguments.of("c []", e8("123", "null", "[]"), "123", null));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("noMonths")
    @DisplayName("TC-CF-061 E7 明細缺席、null、[] 皆 200 回 []")
    void monthsAbsent(String label, String months) throws Exception {
        post("monthly-details", e7("2012-02-15", "1000", months)).andExpect(status().isOk())
                .andExpect(jsonPath("$.monthlyCashFlows.length()").value(0));
    }

    static Stream<Arguments> noMonths() {
        return Stream.of(Arguments.of("a", null), Arguments.of("b", "null"), Arguments.of("c", "[]"));
    }
}
