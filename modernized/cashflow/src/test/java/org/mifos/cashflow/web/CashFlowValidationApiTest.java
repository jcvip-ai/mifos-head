package org.mifos.cashflow.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.math.BigDecimal;
import java.util.StringJoiner;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.ResultMatcher;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CashFlowValidationApiTest {
    private static final String EXP = "CashFlowForm.monthlyCashFlows.expense";
    private static final String REV = "CashFlowForm.monthlyCashFlows.revenue";
    private static final String NOTES = "CashFlowForm.monthlyCashFlows.notes";
    private static final String CUM = "cashFlowForm.cumulativeCashFlow.should.be.greater.than.zero";
    private static final String CAPN = "cashFlowForm.totalCapital.should.not.be.empty";
    private static final String CAP0 = "cashFlowForm.totalCapital.should.be.greater.than.zero";
    private static final String LIABN = "cashFlowForm.totalLiability.should.not.be.empty";
    private static final String LIABNEG = "cashFlowForm.totalLiability.should.be.non.negative";
    private static final String IND = "cashFlowForm.indebtednessRatio.more.than.allowed";
    private static final String BAD = "cashFlow.request.invalid";
    private static final String MSG_CAPN = "Please specify the total capital.";
    private static final String MSG_CAP0 = "Total Capital needs to be a value greater than zero.";
    private static final String MSG_LIABN = "Please specify the total liability.";
    private static final String MSG_LIABNEG = "Total Liability needs to be non negative.";

    @Autowired
    private MockMvc mvc;

    private ResultActions post(String body) throws Exception {
        return mvc.perform(MockMvcRequestBuilders.post("/api/cashflow/validate")
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    /** Java null＝欄位缺席；字串 "null"＝JSON null。 */
    private static String v(String flag, String months, String cap, String liab, String loan, String ratio) {
        StringJoiner j = new StringJoiner(",", "{", "}");
        put(j, "captureCapitalLiabilityInfo", flag);
        put(j, "monthlyCashFlows", months);
        put(j, "totalCapital", cap);
        put(j, "totalLiability", liab);
        put(j, "loanAmount", loan);
        put(j, "indebtednessRatio", ratio);
        return j.toString();
    }

    private static void put(StringJoiner j, String key, String value) {
        if (value != null) {
            j.add("\"" + key + "\":" + value);
        }
    }

    private static String mo(String ym, String rev, String exp) {
        return mon(ym, rev, exp, null);
    }

    private static String mon(String ym, String rev, String exp, String notes) {
        StringJoiner j = new StringJoiner(",", "{", "}");
        j.add("\"month\":\"" + ym + "-01\"");
        put(j, "revenue", rev);
        put(j, "expense", exp);
        put(j, "notes", notes);
        return j.toString();
    }

    private static String l(String... items) {
        return "[" + String.join(",", items) + "]";
    }

    private static String text(int n) {
        return "\"" + "x".repeat(n) + "\"";
    }

    private static ResultMatcher num(String path, String expected) {
        return r -> {
            Object actual = JsonPath.read(r.getResponse().getContentAsString(), path);
            assertEquals(0, new BigDecimal(actual.toString()).compareTo(new BigDecimal(expected)), path + "=" + actual);
        };
    }

    private static void ok(ResultActions r, String exp, String rev) throws Exception {
        r.andExpect(status().isOk()).andExpect(num("$.totalExpenses", exp)).andExpect(num("$.totalRevenues", rev))
                .andExpect(jsonPath("$.errors").doesNotExist());
    }

    private static ResultActions unprocessable(ResultActions r, int count) throws Exception {
        return r.andExpect(status().is(422)).andExpect(jsonPath("$.errors.length()").value(count))
                .andExpect(jsonPath("$.totalExpenses").doesNotExist())
                .andExpect(jsonPath("$.totalRevenues").doesNotExist());
    }

    private static void err(ResultActions r, int i, String code, String... args) throws Exception {
        String p = "$.errors[" + i + "]";
        r.andExpect(jsonPath(p + ".code").value(code)).andExpect(jsonPath(p + ".args.length()").value(args.length));
        for (int k = 0; k < args.length; k++) {
            r.andExpect(jsonPath(p + ".args[" + k + "]").value(args[k]));
        }
    }

    private static void msg(ResultActions r, int i, String message) throws Exception {
        r.andExpect(jsonPath("$.errors[" + i + "].message").value(message));
    }

    @Test @Tag("FR11") @Tag("FR5") @Tag("BR-CF-009") @Tag("BR-CF-004")
    @DisplayName("TC-CF-015 cumulative cash flow should be greater than zero")
    void tc015() throws Exception {
        ResultActions r = unprocessable(post(v("false", l(mo("2012-05", "12", "13"), mo("2012-06", "120", "12"),
                mo("2012-07", "1", "108")), null, null, null, null)), 2);
        err(r, 0, CUM, "May", "2012");
        err(r, 1, CUM, "July", "2012");
    }

    @Test @Tag("FR6") @Tag("BR-CF-009") @Tag("BR-CF-015")
    @DisplayName("TC-CF-016 cumulative not validated when revenue or expense missing")
    void tc016() throws Exception {
        ResultActions r = unprocessable(post(v("false", l(mo("2012-05", "12", "13"), mo("2012-06", "null", "null")),
                null, null, null, null)), 2);
        err(r, 0, EXP, "June", "2012");
        err(r, 1, REV, "June", "2012");
    }

    @Test @Tag("FR6.1") @Tag("BR-CF-022")
    @DisplayName("TC-CF-017 every monthly cash flow is processed")
    void tc017() throws Exception {
        ResultActions r = unprocessable(post(v("false", l(mo("2012-01", "12", "12"), mo("2012-02", "23", "34")),
                null, null, null, null)), 2);
        err(r, 0, CUM, "January", "2012");
        err(r, 1, CUM, "February", "2012");
    }

    @Test @Tag("FR7") @Tag("FR8") @Tag("FR10") @Tag("BR-CF-006") @Tag("BR-CF-007") @Tag("BR-CF-023")
    @DisplayName("TC-CF-018 missing expense or revenue, month name always English")
    void tc018() throws Exception {
        ResultActions a = unprocessable(post(v("false", l(mo("2012-01", "10", "null")), null, null, null, null)), 1);
        err(a, 0, EXP, "January", "2012");
        msg(a, 0, "Please specify expense for January 2012.");
        for (String revenue : new String[] {null, "null"}) {
            ResultActions r = unprocessable(post(v("false", l(mo("2012-03", revenue, "5")), null, null, null, null)), 1);
            err(r, 0, REV, "March", "2012");
            msg(r, 0, "Please specify revenue for March 2012.");
        }
        ResultActions d = unprocessable(mvc.perform(MockMvcRequestBuilders.post("/api/cashflow/validate")
                .header("Accept-Language", "zh-TW").contentType(MediaType.APPLICATION_JSON)
                .content(v("false", l(mo("2012-09", "7", "null")), null, null, null, null))), 1);
        err(d, 0, EXP, "September", "2012");
    }

    @Test @Tag("FR6") @Tag("BR-CF-005")
    @DisplayName("TC-CF-019 errors are collected month by month")
    void tc019() throws Exception {
        ResultActions r = unprocessable(post(v("false", l(mon("2012-01", "null", "null", text(301)),
                mo("2012-02", "null", "5")), null, null, null, null)), 4);
        err(r, 0, EXP, "January", "2012");
        err(r, 1, REV, "January", "2012");
        err(r, 2, NOTES, "January", "2012");
        err(r, 3, REV, "February", "2012");
    }

    @Test @Tag("FR9") @Tag("BR-CF-008")
    @DisplayName("TC-CF-020 notes length limit")
    void tc020() throws Exception {
        for (String notes : new String[] {text(300), "null", "\"\""}) {
            ok(post(v("false", l(mon("2012-02", "10", "5", notes)), null, null, null, null)), "5", "10");
        }
        ResultActions r = unprocessable(post(v("false", l(mon("2012-02", "10", "5", text(301))), null, null, null,
                null)), 1);
        err(r, 0, NOTES, "February", "2012");
        msg(r, 0, "Notes should be less than 300 characters for February 2012.");
    }

    @Test @Tag("FR6") @Tag("BR-CF-005")
    @DisplayName("TC-CF-021 capital and indebtedness checks run even when month errors exist")
    void tc021() throws Exception {
        ResultActions a = unprocessable(post(v("true", l(mo("2012-01", "10", "null")), "null", "5", null, null)), 2);
        err(a, 0, EXP, "January", "2012");
        err(a, 1, CAPN);
        ResultActions b = unprocessable(post(v("true", l(mo("2012-01", "10", "null")), "100", "5", "1000", "1000")), 2);
        err(b, 0, EXP, "January", "2012");
        err(b, 1, IND, "1005.0", "1000.0");
    }

    @Test @Tag("FR6.1") @Tag("FR12.3") @Tag("BR-CF-022") @Tag("BR-CF-021")
    @DisplayName("TC-CF-022 absent monthly cash flows count capital and liability as zero")
    void tc022() throws Exception {
        ok(post(v("false", null, null, null, null, null)), "0", "0");
        err(unprocessable(post(v("true", null, null, null, null, null)), 1), 0, CAP0);
        err(unprocessable(post(v("true", "null", null, null, null, null)), 1), 0, CAP0);
    }

    @Test @Tag("FR6.1") @Tag("BR-CF-022")
    @DisplayName("TC-CF-023 empty monthly cash flows still check capital")
    void tc023() throws Exception {
        err(unprocessable(post(v("true", "[]", "null", "5", null, null)), 1), 0, CAPN);
        err(unprocessable(post(v("true", "[]", "0", "5", null, null)), 1), 0, CAP0);
        ok(post(v("false", "[]", "null", "null", null, null)), "0", "0");
    }

    @Test @Tag("FR12.1") @Tag("FR12.2") @Tag("FR13") @Tag("BR-CF-010") @Tag("BR-CF-011") @Tag("BR-CF-012")
    @Tag("BR-CF-013")
    @DisplayName("TC-CF-024 validate capture cash flow")
    void tc024() throws Exception {
        ok(post(v("true", "[]", "123", "456", null, "0")), "0", "0");
    }

    @Test @Tag("FR12") @Tag("BR-CF-010")
    @DisplayName("TC-CF-025 capital and liability not validated when capture flag is off")
    void tc025() throws Exception {
        ok(post(v("false", "[]", null, null, null, "0")), "0", "0");
    }

    @Test @Tag("FR12.1") @Tag("BR-CF-011")
    @DisplayName("TC-CF-026 total capital is zero")
    void tc026() throws Exception {
        ResultActions r = unprocessable(post(v("true", "[]", "0", "0", null, null)), 1);
        err(r, 0, CAP0);
        msg(r, 0, MSG_CAP0);
    }

    @Test @Tag("FR12.1") @Tag("FR12.2") @Tag("FR20") @Tag("BR-CF-011") @Tag("BR-CF-012")
    @DisplayName("TC-CF-027 total capital and liability null or absent")
    void tc027() throws Exception {
        for (String value : new String[] {"null", null}) {
            ResultActions r = unprocessable(post(v("true", "[]", value, value, null, null)), 2);
            err(r, 0, CAPN);
            err(r, 1, LIABN);
            msg(r, 0, MSG_CAPN);
            msg(r, 1, MSG_LIABN);
        }
    }

    @Test @Tag("FR12.1") @Tag("FR12.2") @Tag("BR-CF-011") @Tag("BR-CF-012")
    @DisplayName("TC-CF-028 total capital and liability negative")
    void tc028() throws Exception {
        ResultActions r = unprocessable(post(v("true", "[]", "-23", "-1", null, null)), 2);
        err(r, 0, CAP0);
        err(r, 1, LIABNEG);
        msg(r, 0, MSG_CAP0);
        msg(r, 1, MSG_LIABNEG);
    }

    @Test @Tag("FR13.1") @Tag("BR-CF-014")
    @DisplayName("TC-CF-029 indebtedness rate greater than or equal to allowed")
    void tc029() throws Exception {
        ResultActions r = unprocessable(post(v("true", "[]", "100", "5", "1000", "1000")), 1);
        err(r, 0, IND, "1005.0", "1000.0");
    }

    @Test @Tag("FR13.1") @Tag("BR-CF-014")
    @DisplayName("TC-CF-030 indebtedness rate with non-terminating decimals")
    void tc030() throws Exception {
        ResultActions r = unprocessable(post(v("true", "[]", "33", "5", "1000", "1000")), 1);
        err(r, 0, IND, "3045.45", "1000.0");
    }

    @Test @Tag("FR13.1") @Tag("BR-CF-014")
    @DisplayName("TC-CF-031 indebtedness rate less than allowed")
    void tc031() throws Exception {
        ResultActions r = post(v("true", "[]", "1000", "5", "1000", "1000")).andExpect(status().isOk())
                .andExpect(jsonPath("$.errors").doesNotExist());
        ok(r, "0", "0");
    }

    @Test @Tag("FR13") @Tag("FR12.3") @Tag("BR-CF-013") @Tag("BR-CF-021")
    @DisplayName("TC-CF-032 when indebtedness rate is validated")
    void tc032() throws Exception {
        ok(post(v("true", "[]", "10", "10", "123", null)), "0", "0");
        ok(post(v("true", "[]", "10", "10", "123", "0")), "0", "0");
        ok(post(v("true", "[]", "10", "10", "null", "123")), "0", "0");
        err(unprocessable(post(v("true", null, "null", "null", "123", "123")), 1), 0, CAP0);
        ok(post(v("false", "[]", "10", "10", "123", "123")), "0", "0");
        err(unprocessable(post(v("true", "[]", "10", "10", "123", "123")), 1), 0, IND, "1330.0", "123.0");
    }

    @Test @Tag("FR12.2") @Tag("FR13.1") @Tag("BR-CF-012") @Tag("BR-CF-014")
    @DisplayName("TC-CF-033 liability zero and rate boundary cases")
    void tc033() throws Exception {
        ok(post(v("true", "[]", "100", "0", "null", "null")), "0", "0");
        err(unprocessable(post(v("true", "[]", "100", "0", "1000", "1000")), 1), 0, IND, "1000.0", "1000.0");
        ok(post(v("true", "[]", "100", "0", "1000", "1000.01")), "0", "0");
        err(unprocessable(post(v("true", "[]", "160", "0", "1", "0.62")), 1), 0, IND, "0.62", "0.62");
    }

    @Test @Tag("FR14") @Tag("BR-CF-015")
    @DisplayName("TC-CF-035 totals through the validate endpoint")
    void tc035() throws Exception {
        ok(post(v("false", l(mo("2012-01", "100", "40"), mo("2012-02", "30", "20")), null, null, null, null)),
                "60", "130");
    }

    @Test @Tag("BR3.4") @Tag("BR2.4")
    @DisplayName("TC-CF-056 request capital is ignored when monthly cash flows are absent")
    void tc056() throws Exception {
        ResultActions r = unprocessable(post(v("true", null, "100", "null", null, null)), 1);
        err(r, 0, CAP0);
        msg(r, 0, MSG_CAP0);
    }

    @Test @Tag("BR2.3") @Tag("BR4.1")
    @DisplayName("TC-CF-057 capital or indebtedness errors suppress totals")
    void tc057() throws Exception {
        ResultActions a = unprocessable(post(v("true", l(mo("2012-01", "100", "40")), "100", "5", "1000", "1000")), 1);
        err(a, 0, IND, "1005.0", "1000.0");
        ResultActions b = unprocessable(post(v("true", l(mo("2012-01", "100", "40")), "0", "5", "null", "null")), 1);
        err(b, 0, CAP0);
        msg(b, 0, MSG_CAP0);
    }

    static Stream<Arguments> tc060Cells() {
        String[] caps = {null, "null", "0", "100"};
        String[][] rows = {{null, "CAP0", "CAP0", "CAP0", "CAP0"}, {"null", "CAP0", "CAP0", "CAP0", "CAP0"},
                {"[]", "CAPN", "CAPN", "CAP0", "OK"}, {"[null]", "BAD", "BAD", "BAD", "BAD"},
                {"[{\"revenue\":1,\"expense\":1}]", "BAD", "BAD", "BAD", "BAD"}};
        Stream.Builder<Arguments> b = Stream.builder();
        for (String[] row : rows) {
            for (int i = 0; i < caps.length; i++) {
                b.add(Arguments.of(row[0], caps[i], row[i + 1]));
            }
        }
        return b.build();
    }

    @ParameterizedTest(name = "months={0} capital={1} -> {2}")
    @MethodSource("tc060Cells")
    @Tag("BR2.4") @Tag("BR3.2") @Tag("BR3.4") @Tag("BR6.3")
    @DisplayName("TC-CF-060 monthly cash flows state by total capital matrix")
    void tc060(String months, String capital, String expected) throws Exception {
        ResultActions r = post(v("true", months, capital, "5", null, null));
        switch (expected) {
            case "CAP0" -> {
                err(unprocessable(r, 1), 0, CAP0);
                msg(r, 0, MSG_CAP0);
            }
            case "CAPN" -> {
                err(unprocessable(r, 1), 0, CAPN);
                msg(r, 0, MSG_CAPN);
            }
            case "OK" -> ok(r, "0", "0");
            default -> r.andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.length()").value(1))
                    .andExpect(jsonPath("$.errors[0].code").value(BAD));
        }
    }
}
