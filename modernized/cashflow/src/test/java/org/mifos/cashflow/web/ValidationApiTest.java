package org.mifos.cashflow.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Locale;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/** OP5 驗證（月份、資本負債、負債比、合計、訊息）。 */
class ValidationApiTest extends ApiTestBase {

    private static final String CUMULATIVE = "cashFlowForm.cumulativeCashFlow.should.be.greater.than.zero";
    private static final String EXPENSE = "CashFlowForm.monthlyCashFlows.expense";
    private static final String REVENUE = "CashFlowForm.monthlyCashFlows.revenue";
    private static final String CAP_EMPTY = "cashFlowForm.totalCapital.should.not.be.empty";
    private static final String CAP_ZERO = "cashFlowForm.totalCapital.should.be.greater.than.zero";
    private static final String LIAB_EMPTY = "cashFlowForm.totalLiability.should.not.be.empty";
    private static final String LIAB_NEG = "cashFlowForm.totalLiability.should.be.non.negative";
    private static final String RATIO = "cashFlowForm.indebtednessRatio.more.than.allowed";

    private JsonNode ok(String body) throws Exception {
        MvcResult r = validate(body);
        assertThat(status(r)).isEqualTo(200);
        JsonNode b = body(r);
        assertThat(b.has("errors")).isFalse();
        return b;
    }

    private JsonNode invalid(String body) throws Exception {
        MvcResult r = validate(body);
        assertThat(status(r)).isEqualTo(422);
        return body(r);
    }

    private void assertArgs(JsonNode error, String a, String b) {
        assertThat(error.get("args").size()).isEqualTo(2);
        assertThat(error.at("/args/0").asString()).isEqualTo(a);
        assertThat(error.at("/args/1").asString()).isEqualTo(b);
    }

    private JsonNode capital(Object flag, Object loan, Object ratio, Object cap, Object liab) throws Exception {
        return invalid(form("[]", flag, loan, ratio, cap, liab));
    }

    @Test
    @DisplayName("TC-CF-013 累計現金流小於等於 0 的月份各報一則")
    void tc013() throws Exception {
        JsonNode b = invalid(form(arr(month("2012-05-01", 12, 13), month("2012-06-01", 120, 12),
                month("2012-07-01", 1, 108)), false, null, null, null, null));
        assertThat(codes(b)).containsExactly(CUMULATIVE, CUMULATIVE);
    }

    @Test
    @DisplayName("TC-CF-014 已有錯誤時略過累計")
    void tc014() throws Exception {
        JsonNode b = invalid(form(arr(month("2012-12-01", 12, 13), month("2013-01-01", null, null)),
                false, null, null, null, null));
        assertThat(codes(b)).containsExactly(EXPENSE, REVENUE);
        assertArgs(b.at("/errors/0"), "January", "2013");
        assertArgs(b.at("/errors/1"), "January", "2013");
    }

    @Test
    @DisplayName("TC-CF-015 累計為 0 也算錯")
    void tc015() throws Exception {
        JsonNode a = invalid(form(arr(month("2012-12-01", 100, 100)), false, null, null, null, null));
        assertThat(codes(a)).containsExactly(CUMULATIVE);
        JsonNode b = ok(form(arr(month("2012-12-01", 101, 100)), false, null, null, null, null));
        assertThat(dec(b, "/totalRevenues")).isEqualByComparingTo("101");
        assertThat(dec(b, "/totalExpenses")).isEqualByComparingTo("100");
    }

    @Test
    @DisplayName("TC-CF-016 有月份錯誤時略過累計與合計，負債比因資本空值不執行")
    void tc016() throws Exception {
        JsonNode b = invalid(form(arr(month("2012-12-01", 100, null)), true, 1000, "10.0", null, 0));
        assertThat(codes(b)).containsExactly(EXPENSE, CAP_EMPTY);
        assertArgs(b.at("/errors/0"), "December", "2012");
        assertThat(b.has("totalRevenues")).isFalse();
        assertThat(b.has("totalExpenses")).isFalse();
    }

    @Test
    @DisplayName("TC-CF-017 多月多欄位錯誤的順序")
    void tc017() throws Exception {
        JsonNode b = invalid(form(arr(month("2012-12-01", null, null), month("2013-01-01", 50, null)),
                false, null, null, null, null));
        assertThat(codes(b)).containsExactly(EXPENSE, REVENUE, EXPENSE);
        assertArgs(b.at("/errors/0"), "December", "2012");
        assertArgs(b.at("/errors/1"), "December", "2012");
        assertArgs(b.at("/errors/2"), "January", "2013");
    }

    @Test
    @DisplayName("TC-CF-018 0 與負數的收支合法")
    void tc018() throws Exception {
        JsonNode b = ok(form(arr(month("2012-12-01", 100, 0), month("2013-01-01", 0, -5)),
                false, null, null, null, null));
        assertThat(dec(b, "/totalRevenues")).isEqualByComparingTo("100");
        assertThat(dec(b, "/totalExpenses")).isEqualByComparingTo("-5");
    }

    @Test
    @DisplayName("TC-CF-019 收入為空值")
    void tc019() throws Exception {
        JsonNode b = invalid(form(arr(month("2012-12-01", null, 5)), false, null, null, null, null));
        assertThat(codes(b)).containsExactly(REVENUE);
        assertArgs(b.at("/errors/0"), "December", "2012");
    }

    @Test
    @DisplayName("TC-CF-020 備註長度 300 合法、301 報錯")
    void tc020() throws Exception {
        String a300 = "a".repeat(300);
        ok(form(arr(monthWithNotes("2012-12-01", 100, 10, a300)), false, null, null, null, null));
        JsonNode b = invalid(form(arr(monthWithNotes("2012-12-01", 100, 10, a300 + "a")),
                false, null, null, null, null));
        assertThat(codes(b)).containsExactly("CashFlowForm.monthlyCashFlows.notes");
        assertArgs(b.at("/errors/0"), "December", "2012");
        assertThat(b.at("/errors/0/message").asString())
                .isEqualTo("Notes should be less than 300 characters for December 2012.");
        ok(form(arr(monthWithNotes("2012-12-01", 100, 10, null)), false, null, null, null, null));
        ok(form(arr(monthWithNotes("2012-12-01", 100, 10, "")), false, null, null, null, null));
    }

    @Test
    @DisplayName("TC-CF-021 資本負債驗證通過")
    void tc021() throws Exception {
        JsonNode b = ok(form("[]", true, null, 0, 123, 456));
        assertThat(dec(b, "/totalRevenues")).isEqualByComparingTo("0");
        assertThat(dec(b, "/totalExpenses")).isEqualByComparingTo("0");
    }

    @Test
    @DisplayName("TC-CF-022 旗標為 false 不驗資本負債")
    void tc022() throws Exception {
        ok(form("[]", false, null, 0, null, null));
    }

    @Test
    @DisplayName("TC-CF-023 總資本為 0")
    void tc023() throws Exception {
        assertThat(codes(capital(true, null, null, 0, 0))).containsExactly(CAP_ZERO);
    }

    @Test
    @DisplayName("TC-CF-024 總資本與總負債皆空值")
    void tc024() throws Exception {
        assertThat(codes(capital(true, null, null, null, null))).containsExactly(CAP_EMPTY, LIAB_EMPTY);
    }

    @Test
    @DisplayName("TC-CF-025 總資本與總負債皆為負數")
    void tc025() throws Exception {
        assertThat(codes(capital(true, null, null, -23, -1))).containsExactly(CAP_ZERO, LIAB_NEG);
    }

    private JsonNode ratioError(Object loan, Object ratio, Object cap, Object liab) throws Exception {
        JsonNode b = capital(true, loan, ratio, cap, liab);
        assertThat(codes(b)).containsExactly(RATIO);
        return b;
    }

    @Test
    @DisplayName("TC-CF-027 負債比超過允許值")
    void tc027() throws Exception {
        JsonNode b = ratioError(1000, "1000.0", 100, 5);
        assertThat(b.at("/errors/0/args/0").doubleValue()).isEqualTo(1005.0);
        assertThat(b.at("/errors/0/args/1").doubleValue()).isEqualTo(1000.0);
    }

    @Test
    @DisplayName("TC-CF-028 負債比為無限小數時不丟例外")
    void tc028() throws Exception {
        JsonNode b = ratioError(1000, "1000.0", 33, 5);
        assertThat(b.at("/errors/0/args/0").doubleValue()).isEqualTo(3045.45);
    }

    @Test
    @DisplayName("TC-CF-029 負債比小於允許值")
    void tc029() throws Exception {
        ok(form("[]", true, 1000, "1000.0", 1000, 5));
    }

    @Test
    @DisplayName("TC-CF-030 負債為 0 合法")
    void tc030() throws Exception {
        JsonNode b = ok(form("[]", true, null, null, 100, 0));
        assertThat(dec(b, "/totalRevenues")).isEqualByComparingTo("0");
        assertThat(dec(b, "/totalExpenses")).isEqualByComparingTo("0");
    }

    @Test
    @DisplayName("TC-CF-031 負債比與允許值相等也報錯")
    void tc031() throws Exception {
        JsonNode b = ratioError(995, "100.0", 1000, 5);
        assertThat(b.at("/errors/0/args/0").doubleValue()).isEqualTo(100.0);
        assertThat(b.at("/errors/0/args/1").doubleValue()).isEqualTo(100.0);
    }

    @Test
    @DisplayName("TC-CF-032 負債比用 HALF_EVEN 捨入")
    void tc032() throws Exception {
        JsonNode b = ratioError("0.01", "0.12", 8, 0);
        assertThat(b.at("/errors/0/args/0").doubleValue()).isEqualTo(0.12);
        assertThat(b.at("/errors/0/args/1").doubleValue()).isEqualTo(0.12);
    }

    @Test
    @DisplayName("TC-CF-034 總收入與總支出只在無錯誤時提供")
    void tc034() throws Exception {
        JsonNode a = ok(form(arr(month("2012-12-01", 100, 40), month("2013-01-01", 50, 10)),
                false, null, null, null, null));
        assertThat(dec(a, "/totalRevenues")).isEqualByComparingTo("150");
        assertThat(dec(a, "/totalExpenses")).isEqualByComparingTo("50");
        JsonNode b = invalid(form(arr(month("2012-12-01", 100, 40), month("2013-01-01", 50, null)),
                false, null, null, null, null));
        assertThat(b.has("totalRevenues")).isFalse();
        assertThat(b.has("totalExpenses")).isFalse();
    }

    @Test
    @DisplayName("TC-CF-039 明細缺省時總資本為 0，空清單時依請求值")
    void tc039() throws Exception {
        assertThat(codes(invalid(form(null, true, null, null, null, 0)))).contains(CAP_ZERO);
        assertThat(codes(invalid(form(null, true, null, null, 500, 0)))).contains(CAP_ZERO);
        assertThat(codes(invalid(form("[]", true, null, null, null, 0)))).contains(CAP_EMPTY);
    }

    @Test
    @DisplayName("TC-CF-049 月份錯誤的代碼、參數與訊息")
    void tc049() throws Exception {
        JsonNode b = invalid(form(arr(month("2012-12-01", 100, null)), false, null, null, null, null));
        assertThat(b.get("errors").size()).isEqualTo(1);
        assertThat(b.at("/errors/0/code").asString()).isEqualTo(EXPENSE);
        assertArgs(b.at("/errors/0"), "December", "2012");
        assertThat(b.at("/errors/0/message").asString()).isEqualTo("Please specify expense for December 2012.");
    }

    @Test
    @DisplayName("TC-CF-050 負債比錯誤的代碼與參數")
    void tc050() throws Exception {
        JsonNode b = ratioError(1000, "1000.0", 100, 5);
        assertThat(b.get("errors").size()).isEqualTo(1);
        assertThat(b.at("/errors/0/args/0").doubleValue()).isEqualTo(1005.0);
        assertThat(b.at("/errors/0/args/1").doubleValue()).isEqualTo(1000.0);
    }

    @ParameterizedTest(name = "[{index}] {1}")
    @DisplayName("TC-CF-051 五個無參數代碼的訊息")
    @CsvSource(delimiter = '|', textBlock = """
            {"monthlyCashFlows":[{"month":"2012-12-01","revenue":100,"expense":100}],"captureCapitalLiabilityInfo":false} | cashFlowForm.cumulativeCashFlow.should.be.greater.than.zero | Cumulative cash flow for {0} {1} should be greater than zero.
            {"monthlyCashFlows":[],"captureCapitalLiabilityInfo":true,"totalLiability":0} | cashFlowForm.totalCapital.should.not.be.empty | Please specify the total capital.
            {"monthlyCashFlows":[],"captureCapitalLiabilityInfo":true,"totalCapital":0,"totalLiability":0} | cashFlowForm.totalCapital.should.be.greater.than.zero | Total Capital needs to be a value greater than zero.
            {"monthlyCashFlows":[],"captureCapitalLiabilityInfo":true,"totalCapital":100} | cashFlowForm.totalLiability.should.not.be.empty | Please specify the total liability.
            {"monthlyCashFlows":[],"captureCapitalLiabilityInfo":true,"totalCapital":100,"totalLiability":-1} | cashFlowForm.totalLiability.should.be.non.negative | Total Liability needs to be non negative.
            """)
    void tc051(String content, String code, String message) throws Exception {
        JsonNode b = invalid(content);
        assertThat(b.get("errors").size()).isEqualTo(1);
        assertThat(b.at("/errors/0/code").asString()).isEqualTo(code);
        assertThat(b.at("/errors/0/message").asString()).isEqualTo(message);
    }

    @Test
    @DisplayName("TC-CF-052 JVM 語系為 zh_TW 時月名仍為英文")
    void tc052() throws Exception {
        Locale original = Locale.getDefault();
        try {
            Locale.setDefault(Locale.TAIWAN);
            JsonNode b = invalid(form(arr(month("2012-12-01", 100, null)), false, null, null, null, null));
            assertArgs(b.at("/errors/0"), "December", "2012");
        } finally {
            Locale.setDefault(original);
        }
    }

    @Test
    @DisplayName("TC-CF-054 422 本體只含 errors")
    void tc054() throws Exception {
        JsonNode b = invalid(form(arr(month("2012-12-01", 100, null)), true, 1000, "10.0", null, 0));
        assertThat(b.propertyNames()).containsExactly("errors");
        assertThat(codes(b)).isEqualTo(List.of(EXPENSE, CAP_EMPTY));
        b.get("errors").forEach(e -> assertThat(e.propertyNames()).containsExactlyInAnyOrder("code", "args", "message"));
    }

    @ParameterizedTest(name = "[{index}] {0}")
    @DisplayName("TC-CF-059 OP5 請求不合法回 400")
    @ValueSource(strings = {"", "not json",
        "{\"monthlyCashFlows\":[{\"month\":\"2012-13-45\",\"revenue\":1,\"expense\":1}]}"})
    void tc059(String content) throws Exception {
        MvcResult r = validate(content);
        assertThat(status(r)).isEqualTo(400);
        assertThat(body(r).get("error").asString()).isEqualTo("BAD_REQUEST");
    }
}
