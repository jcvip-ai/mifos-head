package org.mifos.cashflow.web;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/** OP6～OP8（還款能力、撥款月調整、放款用資料）。 */
class CalcApiTest extends ApiTestBase {

    private static final String REPAY = BASE + "/repayment-capacity";
    private static final String DISB = BASE + "/disbursement-adjustment";
    private static final String LOAN_CF = BASE + "/loan-account-cash-flow";

    private JsonNode ok(String path, String body) throws Exception {
        MvcResult r = post(path, body);
        assertThat(status(r)).isEqualTo(200);
        return body(r);
    }

    private void assertBad(String path, String body) throws Exception {
        MvcResult r = post(path, body);
        assertThat(status(r)).isEqualTo(400);
        assertThat(body(r).get("error").asString()).isEqualTo("BAD_REQUEST");
    }

    private static String repay(Object rev, Object exp, Object loan, Object inst) {
        return "{\"totalRevenues\":" + rev + ",\"totalExpenses\":" + exp + ",\"loanAmount\":" + loan
                + ",\"totalInstallmentAmount\":" + inst + "}";
    }

    private static String disb(String months, Object loan, String date) {
        return "{\"monthlyCashFlows\":" + months + ",\"loanAmount\":" + loan + ",\"disbursementDate\":"
                + (date == null ? "null" : "\"" + date + "\"") + "}";
    }

    private static String loanCf(String months, Object cap, Object liab) {
        return "{\"monthlyCashFlows\":" + months + ",\"totalCapital\":" + cap + ",\"totalLiability\":" + liab + "}";
    }

    private void assertMonth(JsonNode m, String date, String revenue, String expenses, String cumulative) {
        assertThat(m.get("monthDate").asString()).isEqualTo(date);
        assertThat(dec(m, "/revenue")).isEqualByComparingTo(revenue);
        assertThat(dec(m, "/expenses")).isEqualByComparingTo(expenses);
        assertThat(dec(m, "/cumulativeCashFlow")).isEqualByComparingTo(cumulative);
    }

    private static final String TWO = arr(month("2012-12-01", 100, 40), month("2013-01-01", 50, 10));

    @Test
    @DisplayName("TC-CF-035 累計依月份日期而非清單位置")
    void tc035() throws Exception {
        JsonNode b = ok(LOAN_CF, loanCf(arr(month("2013-01-01", 50, 10), month("2012-12-01", 100, 40)), 123, 456));
        JsonNode list = b.get("monthlyCashFlow");
        assertMonth(list.get(0), "2013-01-01", "50", "10", "100");
        assertMonth(list.get(1), "2012-12-01", "100", "40", "60");
    }

    @Test
    @DisplayName("TC-CF-036 還款能力 HALF_UP")
    void tc036() throws Exception {
        assertThat(dec(ok(REPAY, repay(55, 76, 1000, 60)), "/repaymentCapacity")).isEqualByComparingTo("1631.67");
    }

    @Test
    @DisplayName("TC-CF-037 還款能力 0.125 進位為 0.13")
    void tc037() throws Exception {
        assertThat(dec(ok(REPAY, repay("1.01", "1.00", 0, 8)), "/repaymentCapacity")).isEqualByComparingTo("0.13");
    }

    @Test
    @DisplayName("TC-CF-040 OP8 轉成放款用資料")
    void tc040() throws Exception {
        JsonNode b = ok(LOAN_CF, loanCf(arr(monthWithNotes("2012-12-01", 100, 40, "a"), month("2013-01-01", 50, 10)), 123, 456));
        assertMonth(b.at("/monthlyCashFlow/0"), "2012-12-01", "100", "40", "60");
        assertThat(b.at("/monthlyCashFlow/0/notes").asString()).isEqualTo("a");
        assertMonth(b.at("/monthlyCashFlow/1"), "2013-01-01", "50", "10", "100");
        assertThat(b.at("/monthlyCashFlow/1/notes").isNull() || b.at("/monthlyCashFlow/1/notes").isMissingNode()).isTrue();
        assertThat(dec(b, "/totalCapital")).isEqualByComparingTo("123");
        assertThat(dec(b, "/totalLiability")).isEqualByComparingTo("456");
    }

    @Test
    @DisplayName("TC-CF-041 撥款月調整不寫回，OP8 不受影響")
    void tc041() throws Exception {
        JsonNode a = ok(DISB, disb(TWO, 1000, "2012-12-15"));
        assertMonth(a.at("/monthlyCashFlow/0"), "2012-12-01", "1100", "40", "1060");
        assertMonth(a.at("/monthlyCashFlow/1"), "2013-01-01", "50", "10", "1100");
        JsonNode b = ok(LOAN_CF, loanCf(TWO, 123, 456));
        assertMonth(b.at("/monthlyCashFlow/0"), "2012-12-01", "100", "40", "60");
        assertMonth(b.at("/monthlyCashFlow/1"), "2013-01-01", "50", "10", "100");
    }

    @Test
    @DisplayName("TC-CF-042 撥款日在第二個月")
    void tc042() throws Exception {
        JsonNode a = ok(DISB, disb(TWO, 1000, "2013-01-05"));
        assertMonth(a.at("/monthlyCashFlow/0"), "2012-12-01", "100", "40", "60");
        assertMonth(a.at("/monthlyCashFlow/1"), "2013-01-01", "1050", "10", "1100");
    }

    @Test
    @DisplayName("TC-CF-043 撥款月 revenue 為空值時回 200，revenue 取貸款金額")
    void tc043() throws Exception {
        JsonNode a = ok(DISB, disb(arr(month("2012-12-01", null, 40)), 1000, "2012-12-15"));
        assertThat(dec(a, "/monthlyCashFlow/0/revenue")).isEqualByComparingTo("1000");
    }

    @ParameterizedTest(name = "[{index}] {0}")
    @DisplayName("TC-CF-060 OP6 請求不合法")
    @ValueSource(strings = {"{\"totalRevenues\":55,\"totalExpenses\":76,\"loanAmount\":1000}", "not json"})
    void tc060(String content) throws Exception {
        assertBad(REPAY, content);
    }

    @ParameterizedTest(name = "[{index}] {0}")
    @DisplayName("TC-CF-061 OP7 請求不合法")
    @ValueSource(strings = {
        "{\"monthlyCashFlows\":[{\"month\":\"2012-12-01\",\"revenue\":100,\"expense\":40}],\"loanAmount\":1000}",
        "not json",
        "{\"monthlyCashFlows\":[{\"month\":\"2012-12-01\",\"revenue\":100,\"expense\":40}],\"loanAmount\":1000,\"disbursementDate\":\"2012-12-15T00:00:00\"}"})
    void tc061(String content) throws Exception {
        assertBad(DISB, content);
    }

    @ParameterizedTest(name = "[{index}] {0}")
    @DisplayName("TC-CF-062 OP8 請求不合法")
    @ValueSource(strings = {"{\"totalCapital\":123,\"totalLiability\":456}", "not json",
        "{\"monthlyCashFlows\":[{\"month\":\"2012-13-45\",\"revenue\":1,\"expense\":1}]}"})
    void tc062(String content) throws Exception {
        assertBad(LOAN_CF, content);
    }

    @ParameterizedTest(name = "[{index}] {0}")
    @DisplayName("TC-CF-064 含時間的月份在 OP5、OP7、OP8、OP9 皆回 400")
    @CsvSource(delimiter = '|', textBlock = """
            /validation | {"monthlyCashFlows":[{"month":"2012-12-01T00:00:00","revenue":100,"expense":40}],"captureCapitalLiabilityInfo":false}
            /disbursement-adjustment | {"monthlyCashFlows":[{"month":"2012-12-01T00:00:00","revenue":100,"expense":40}],"loanAmount":1000,"disbursementDate":"2012-12-15"}
            /loan-account-cash-flow | {"monthlyCashFlows":[{"month":"2012-12-01T00:00:00","revenue":100,"expense":40}],"totalCapital":123,"totalLiability":456}
            '' | {"monthlyCashFlows":[{"month":"2012-12-01T00:00:00","revenue":100,"expense":40}],"totalCapital":123,"totalLiability":456}
            """)
    void tc064(String path, String content) throws Exception {
        assertBad(BASE + path, content);
    }

    @ParameterizedTest(name = "[{index}] {0}")
    @DisplayName("TC-CF-065 OP6 業務輸入不合法")
    @ValueSource(strings = {"{\"totalRevenues\":55,\"totalExpenses\":76,\"loanAmount\":1000,\"totalInstallmentAmount\":0}",
        "{\"totalRevenues\":null,\"totalExpenses\":76,\"loanAmount\":1000,\"totalInstallmentAmount\":60}",
        "{\"totalRevenues\":55,\"totalExpenses\":null,\"loanAmount\":1000,\"totalInstallmentAmount\":60}"})
    void tc065(String content) throws Exception {
        assertBad(REPAY, content);
    }

    @Test
    @DisplayName("TC-CF-066 OP7 業務輸入不合法")
    void tc066() throws Exception {
        assertBad(DISB, disb(arr(month("2012-12-01", 100, 40)), null, "2012-12-15"));
        assertBad(DISB, disb(arr(month("2012-12-01", 100, 40), month("2013-01-01", null, 10)), 1000, "2012-12-15"));
        assertBad(DISB, disb(arr(month("2012-12-01", 100, null)), 1000, "2012-12-15"));
    }

    @Test
    @DisplayName("TC-CF-067 同一表單 OP8 回 400，OP5 回 422")
    void tc067() throws Exception {
        String months = arr(month("2012-12-01", null, 5));
        assertBad(LOAN_CF, loanCf(months, null, null));
        MvcResult r = validate(form(months, false, null, null, null, null));
        assertThat(status(r)).isEqualTo(422);
        JsonNode b = body(r);
        assertThat(b.at("/errors/0/code").asString()).isEqualTo("CashFlowForm.monthlyCashFlows.revenue");
        assertThat(b.at("/errors/0/args/0").asString()).isEqualTo("December");
        assertThat(b.at("/errors/0/args/1").asString()).isEqualTo("2012");
    }

    @Test
    @DisplayName("TC-CF-069 撥款月 revenue 為空值，累計把空值當 0 再加貸款金額")
    void tc069() throws Exception {
        JsonNode a = ok(DISB, disb(arr(month("2012-12-01", null, 40), month("2013-01-01", 50, 10)), 1000, "2012-12-15"));
        assertMonth(a.at("/monthlyCashFlow/0"), "2012-12-01", "1000", "40", "960");
        assertMonth(a.at("/monthlyCashFlow/1"), "2013-01-01", "50", "10", "1000");
    }
}
