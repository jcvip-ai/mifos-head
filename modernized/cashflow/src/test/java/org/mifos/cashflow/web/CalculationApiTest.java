package org.mifos.cashflow.web;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.nullValue;

@SpringBootTest
@AutoConfigureMockMvc
class CalculationApiTest extends ApiTestSupport {

    private static final String E7 = "/api/cashflow/monthly-details";
    private static final String E8 = "/api/cashflow/loan-account-cash-flow";

    private ResultActions repay(String rev, String exp, String loan, String inst) throws Exception {
        return post("/api/cashflow/repayment-capacity", obj("totalRevenues", rev, "totalExpenses", exp,
                "loanAmount", loan, "totalInstallmentAmount", inst));
    }

    private ResultActions disb(String date, String loan, String months) throws Exception {
        return post(E7, obj("disbursementDate", q(date), "loanAmount", loan, "monthlyCashFlows", months));
    }

    private ResultActions transform(String cap, String liab, String months) throws Exception {
        return post(E8, obj("totalCapital", cap, "totalLiability", liab, "monthlyCashFlows", months));
    }

    private static void line(ResultActions r, int i, String month, String rev, String exp, String cum) throws Exception {
        String p = "$.monthlyCashFlows[" + i + "]";
        r.andExpect(jsonPath(p + ".month").value(month));
        assertNum(r, p + ".revenue", rev);
        assertNum(r, p + ".expense", exp);
        assertNum(r, p + ".cumulativeCashFlow", cum);
    }

    @Test
    @DisplayName("TC-CF-038 repayment capacity")
    void repaymentCapacity() throws Exception {
        ResultActions r = repay("55", "76", "1000", "60").andExpect(status().isOk());
        assertNum(r, "$.repaymentCapacity", "1631.67");
    }

    @Test
    @DisplayName("TC-CF-039 repayment capacity rounds HALF_UP")
    void repaymentHalfUp() throws Exception {
        ResultActions r = repay("10.01", "0", "0", "8").andExpect(status().isOk());
        assertNum(r, "$.repaymentCapacity", "125.13");
    }

    @Test
    @DisplayName("TC-CF-040 repayment capacity invalid inputs -> 400")
    void repaymentInvalid() throws Exception {
        expect400(repay("55", "76", "1000", "0"));
        expect400(repay("55", null, "1000", "60"));
        expect400(repay("55", "76", null, "60"));
    }

    @Test
    @DisplayName("TC-CF-041 total balance")
    void totalBalance() throws Exception {
        ResultActions r = post("/api/cashflow/total-balance", obj("totalRevenues", "55", "totalExpenses", "76"))
                .andExpect(status().isOk());
        assertNum(r, "$.totalBalance", "-21");
        expect400(post("/api/cashflow/total-balance", obj("totalRevenues", "55", "totalExpenses", null)));
    }

    @Test
    @DisplayName("TC-CF-042 disbursement month revenue and cumulative")
    void disbursementMonth() throws Exception {
        ResultActions r = disb("2012-02-15", "1000",
                arr(m("2012-01", "100", "30"), m("2012-02", null, "50"), m("2012-03", "20", "10")))
                .andExpect(status().isOk());
        line(r, 0, "2012-01-01", "100", "30", "70");
        line(r, 1, "2012-02-01", "1000", "50", "1020");
        line(r, 2, "2012-03-01", "20", "10", "1030");
    }

    static Stream<Arguments> crossMonth() {
        return Stream.of(
                Arguments.of("2012-02-29", arr(m("2012-02", "10", "5"), m("2012-03", "20", "10")), "2012-02-01", "2012-03-01"),
                Arguments.of("2012-01-31", arr(m("2012-01", "10", "5"), m("2012-02", "20", "10")), "2012-01-01", "2012-02-01"));
    }

    @ParameterizedTest(name = "disb={0}")
    @MethodSource("crossMonth")
    @DisplayName("TC-CF-043 disbursement date not at month start")
    void disbursementCrossMonth(String date, String months, String first, String second) throws Exception {
        ResultActions r = disb(date, "1000", months).andExpect(status().isOk());
        line(r, 0, first, "1010", "5", "1005");
        line(r, 1, second, "20", "10", "1015");
    }

    @Test
    @DisplayName("TC-CF-044 loan amount decimal conversion")
    void loanDecimal() throws Exception {
        ResultActions r = disb("2012-02-10", "1000.10", arr(m("2012-02", "20.25", "5"))).andExpect(status().isOk());
        line(r, 0, "2012-02-01", "1020.35", "5", "1015.35");
    }

    @Test
    @DisplayName("TC-CF-045 null revenue outside disbursement month or null expense -> 400")
    void disbursementNulls() throws Exception {
        expect400(disb("2012-02-15", "1000", arr(m("2012-01", null, "30"), m("2012-02", "10", "5"))));
        expect400(disb("2012-02-15", "1000", arr(m("2012-02", "10", null))));
    }

    @Test
    @DisplayName("TC-CF-046 null loan amount")
    void loanNull() throws Exception {
        expect400(disb("2012-02-15", null, arr(m("2012-03", "20", "10"))));
        ResultActions r = disb("2012-02-15", null, arr(m("2012-01", "10", "5"))).andExpect(status().isOk());
        line(r, 0, "2012-01-01", "10", "5", "5");
    }

    @Test
    @DisplayName("TC-CF-047 transform to loan account cash flow")
    void transform() throws Exception {
        ResultActions r = transform("123", "456",
                arr(m("2012-05", "12", "13"), m("2012-06", "120", "12"), m("2012-07", "1", "108")))
                .andExpect(status().isOk());
        line(r, 0, "2012-05-01", "12", "13", "-1");
        line(r, 1, "2012-06-01", "120", "12", "107");
        line(r, 2, "2012-07-01", "1", "108", "0");
        assertNum(r, "$.totalCapital", "123");
        assertNum(r, "$.totalLiability", "456");
    }

    @Test
    @DisplayName("TC-CF-048 transform with null revenue or expense -> 400")
    void transformNulls() throws Exception {
        expect400(transform(null, null, arr(m("2012-05", null, "13"))));
        expect400(transform(null, null, arr(m("2012-05", "12", null))));
    }

    @Test
    @DisplayName("TC-CF-056 transform keeps request order")
    void orderKept() throws Exception {
        ResultActions r = transform(null, null, arr(m("2012-06", "5", "1"), m("2012-05", "10", "2")))
                .andExpect(status().isOk());
        line(r, 0, "2012-06-01", "5", "1", "12");
        line(r, 1, "2012-05-01", "10", "2", "8");
    }

    @Test
    @DisplayName("TC-CF-058 totals when details absent, null or empty")
    void noDetailTotals() throws Exception {
        for (String months : new String[] {ABSENT, null}) {
            ResultActions r = transform("123", "456", months).andExpect(status().isOk())
                    .andExpect(jsonPath("$.monthlyCashFlows.length()").value(0));
            assertNum(r, "$.totalCapital", "0");
            assertNum(r, "$.totalLiability", "0");
        }
        ResultActions r = transform("123", null, "[]").andExpect(status().isOk())
                .andExpect(jsonPath("$.monthlyCashFlows.length()").value(0))
                .andExpect(jsonPath("$.totalLiability").value(nullValue()));
        assertNum(r, "$.totalCapital", "123");
    }

    @Test
    @DisplayName("TC-CF-061 disbursement months absent, null or empty")
    void monthsAbsent() throws Exception {
        for (String months : new String[] {ABSENT, null, "[]"}) {
            disb("2012-02-15", "1000", months).andExpect(status().isOk())
                    .andExpect(jsonPath("$.monthlyCashFlows.length()").value(0));
        }
    }
}
