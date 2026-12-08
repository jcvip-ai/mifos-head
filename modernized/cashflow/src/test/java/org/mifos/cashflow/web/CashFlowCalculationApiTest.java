package org.mifos.cashflow.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.math.BigDecimal;
import java.util.StringJoiner;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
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
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.ResultMatcher;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CashFlowCalculationApiTest {
    private static final String BAD = "cashFlow.request.invalid";
    private static final String REPAY = "/api/cashflow/repayment-capacity";
    private static final String LOAN_ACCOUNT = "/api/cashflow/loan-account-cash-flow";
    private static final String DISBURSE = "/api/cashflow/disbursement-adjustment";

    @Autowired
    private MockMvc mvc;
    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void cleanDatabase() {
        jdbc.update("delete from monthly_cash_flow_details");
        jdbc.update("delete from cash_flow");
    }

    private ResultActions post(String url, String body) throws Exception {
        return mvc.perform(MockMvcRequestBuilders.post(url).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private static void put(StringJoiner j, String key, String value) {
        if (value != null) {
            j.add("\"" + key + "\":" + value);
        }
    }

    /** Java null＝欄位缺席；字串 "null"＝JSON null。 */
    private static String mo(String ym, String rev, String exp, String notes) {
        StringJoiner j = new StringJoiner(",", "{", "}");
        j.add("\"month\":\"" + ym + "-01\"");
        put(j, "revenue", rev);
        put(j, "expense", exp);
        put(j, "notes", notes);
        return j.toString();
    }

    private static String mo(String ym, String rev, String exp) {
        return mo(ym, rev, exp, null);
    }

    private static String l(String... items) {
        return "[" + String.join(",", items) + "]";
    }

    private static ResultMatcher num(String path, String expected) {
        return r -> {
            Object actual = JsonPath.read(r.getResponse().getContentAsString(), path);
            assertEquals(0, new BigDecimal(actual.toString()).compareTo(new BigDecimal(expected)), path + "=" + actual);
        };
    }

    private static void bad(ResultActions r) throws Exception {
        r.andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.length()").value(1))
                .andExpect(jsonPath("$.errors[0].code").value(BAD));
    }

    private ResultActions repay(String rev, String exp, String loan, String inst) throws Exception {
        StringJoiner j = new StringJoiner(",", "{", "}");
        put(j, "totalRevenues", rev);
        put(j, "totalExpenses", exp);
        put(j, "loanAmount", loan);
        put(j, "installmentTotal", inst);
        return post(REPAY, j.toString());
    }

    private ResultActions loanAccount(String months) throws Exception {
        return post(LOAN_ACCOUNT, "{\"monthlyCashFlows\":" + months + "}");
    }

    private ResultActions disburse(String loan, String months) throws Exception {
        StringJoiner j = new StringJoiner(",", "{", "}");
        j.add("\"disbursementDate\":\"2012-02-15\"");
        put(j, "loanAmount", loan);
        put(j, "monthlyCashFlows", months);
        return post(DISBURSE, j.toString());
    }

    private static void row(ResultActions r, int i, String ym, String rev, String exp, String cum) throws Exception {
        String p = "$[" + i + "]";
        r.andExpect(jsonPath(p + ".month").value(ym + "-01")).andExpect(num(p + ".revenue", rev))
                .andExpect(num(p + ".expense", exp)).andExpect(num(p + ".cumulativeCashFlow", cum));
    }

    private static void cumulatives(ResultActions r, String... expected) throws Exception {
        for (int i = 0; i < expected.length; i++) {
            r.andExpect(num("$.monthlyCashFlows[" + i + "].cumulativeCashFlow", expected[i]));
        }
    }

    @Test @Tag("FR15") @Tag("BR-CF-016")
    @DisplayName("TC-CF-036 repayment capacity")
    void tc036() throws Exception {
        repay("55", "76", "1000", "60").andExpect(status().isOk()).andExpect(num("$.repaymentCapacity", "1631.67"));
    }

    @Test @Tag("FR15") @Tag("BR-CF-016")
    @DisplayName("TC-CF-037 repayment capacity rounds half up")
    void tc037() throws Exception {
        repay("0", "0", "1", "160").andExpect(status().isOk()).andExpect(num("$.repaymentCapacity", "0.63"));
        repay("10", "30", "0", "40").andExpect(status().isOk()).andExpect(num("$.repaymentCapacity", "-50.00"));
    }

    @Test @Tag("FR15.1") @Tag("BR-CF-016")
    @DisplayName("TC-CF-038 repayment capacity with invalid input")
    void tc038() throws Exception {
        bad(repay("null", "76", "1000", "60"));
        bad(repay("55", null, "1000", "60"));
        bad(repay("55", "76", "null", "60"));
        bad(repay("55", "76", "1000", "null"));
        bad(repay("55", "76", "1000", "0"));
    }

    @Test @Tag("FR17") @Tag("BR-CF-020")
    @DisplayName("TC-CF-039 transform to loan account cash flow")
    void tc039() throws Exception {
        post(LOAN_ACCOUNT, "{\"monthlyCashFlows\":" + l(mo("2012-01", "12", "12", "\"a\""),
                mo("2012-02", "23", "34", "\"b\"")) + ",\"totalCapital\":123,\"totalLiability\":456}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.monthlyCashFlows.length()").value(2))
                .andExpect(jsonPath("$.monthlyCashFlows[0].month").value("2012-01-01"))
                .andExpect(num("$.monthlyCashFlows[0].cumulativeCashFlow", "0"))
                .andExpect(jsonPath("$.monthlyCashFlows[0].notes").value("a"))
                .andExpect(num("$.monthlyCashFlows[0].revenue", "12"))
                .andExpect(num("$.monthlyCashFlows[0].expense", "12"))
                .andExpect(jsonPath("$.monthlyCashFlows[1].month").value("2012-02-01"))
                .andExpect(num("$.monthlyCashFlows[1].cumulativeCashFlow", "-11"))
                .andExpect(jsonPath("$.monthlyCashFlows[1].notes").value("b"))
                .andExpect(num("$.monthlyCashFlows[1].revenue", "23"))
                .andExpect(num("$.monthlyCashFlows[1].expense", "34"))
                .andExpect(num("$.totalCapital", "123")).andExpect(num("$.totalLiability", "456"));
    }

    @Test @Tag("FR5") @Tag("BR-CF-004")
    @DisplayName("TC-CF-040 cumulative cash flow by date, independent of list order")
    void tc040() throws Exception {
        String may = mo("2012-05", "12", "13");
        String june = mo("2012-06", "120", "12");
        String july = mo("2012-07", "1", "108");
        cumulatives(loanAccount(l(may, june, july)).andExpect(status().isOk()), "-1", "107", "0");
        cumulatives(loanAccount(l(july, may, june)).andExpect(status().isOk()), "0", "-1", "107");
    }

    @Test @Tag("FR5.1") @Tag("BR-CF-004")
    @DisplayName("TC-CF-041 transform with null revenue or expense")
    void tc041() throws Exception {
        bad(loanAccount(l(mo("2012-01", "12", "null"))));
        bad(loanAccount(l(mo("2012-01", "null", "12"))));
    }

    @Test @Tag("FR16") @Tag("BR-CF-017")
    @DisplayName("TC-CF-042 disbursement adjustment")
    void tc042() throws Exception {
        ResultActions r = disburse("1000", l(mo("2012-01", "100", "40"), mo("2012-02", "70", "30"),
                mo("2012-03", "200", "50"))).andExpect(status().isOk());
        row(r, 0, "2012-01", "100", "40", "60");
        row(r, 1, "2012-02", "1070", "30", "1100");
        row(r, 2, "2012-03", "200", "50", "1250");
    }

    @Test @Tag("FR16.1") @Tag("BR-CF-017")
    @DisplayName("TC-CF-043 disbursement month with null revenue counts as zero")
    void tc043() throws Exception {
        ResultActions r = disburse("1000", l(mo("2012-01", "100", "40"), mo("2012-02", "null", "30"),
                mo("2012-03", "200", "50"))).andExpect(status().isOk());
        row(r, 0, "2012-01", "100", "40", "60");
        row(r, 1, "2012-02", "1000", "30", "1030");
        row(r, 2, "2012-03", "200", "50", "1180");
    }

    @Test @Tag("FR16.1") @Tag("BR-CF-017")
    @DisplayName("TC-CF-044 months after disbursement are adjusted even without the disbursement month")
    void tc044() throws Exception {
        row(disburse("1000", l(mo("2012-03", "200", "50"))).andExpect(status().isOk()), 0, "2012-03", "200", "50",
                "1150");
    }

    @Test @Tag("FR5.1") @Tag("BR-CF-004") @Tag("BR-CF-017")
    @DisplayName("TC-CF-045 disbursement adjustment with null revenue or expense")
    void tc045() throws Exception {
        bad(disburse("1000", l(mo("2012-01", "null", "40"), mo("2012-02", "70", "30"))));
        bad(disburse("1000", l(mo("2012-01", "100", "40"), mo("2012-02", "70", "null"))));
        bad(disburse("1000", l(mo("2012-01", "100", "40"), mo("2012-02", "70", "30"), mo("2012-03", "null", "50"))));
    }

    @Test @Tag("FR16.2") @Tag("BR-CF-017")
    @DisplayName("TC-CF-046 disbursement adjustment without loan amount")
    void tc046() throws Exception {
        bad(disburse("null", l(mo("2012-01", "100", "40"), mo("2012-02", "70", "30"))));
    }

    @Test @Tag("BR4.5")
    @DisplayName("TC-CF-059 missing loan amount only matters for months on or after disbursement")
    void tc059() throws Exception {
        bad(disburse("null", l(mo("2012-03", "200", "50"))));
        row(disburse("null", l(mo("2012-01", "100", "40"))).andExpect(status().isOk()), 0, "2012-01", "100", "40",
                "60");
    }

    static Stream<Arguments> tc061Cells() {
        String[] ops = {"save", "disbursement", "loan"};
        String[] states = {null, "null", "[]", "[null]"};
        Stream.Builder<Arguments> b = Stream.builder();
        for (String op : ops) {
            for (String state : states) {
                b.add(Arguments.of(op, state));
            }
        }
        return b.build();
    }

    @ParameterizedTest(name = "{0} monthlyCashFlows={1}")
    @MethodSource("tc061Cells")
    @Tag("BR2.10") @Tag("BR5.1") @Tag("BR4.4") @Tag("BR4.6") @Tag("BR6.3")
    @DisplayName("TC-CF-061 monthly cash flows state for save, disbursement and transform")
    void tc061(String op, String months) throws Exception {
        StringJoiner j = new StringJoiner(",", "{", "}");
        String url = switch (op) {
            case "save" -> "/api/cashflow";
            case "disbursement" -> DISBURSE;
            default -> LOAN_ACCOUNT;
        };
        if (op.equals("disbursement")) {
            j.add("\"disbursementDate\":\"2012-02-15\"");
        } else {
            j.add("\"totalCapital\":123").add("\"totalLiability\":456");
        }
        put(j, "monthlyCashFlows", months);
        ResultActions r = post(url, j.toString());
        if ("[null]".equals(months)) {
            bad(r);
            return;
        }
        r.andExpect(status().isOk());
        switch (op) {
            case "save" -> {
                r.andExpect(jsonPath("$.id").isNumber());
                assertEquals(1, jdbc.queryForObject("select count(*) from cash_flow where capital is null "
                        + "and liability is null", Integer.class));
                assertEquals(0, jdbc.queryForObject("select count(*) from monthly_cash_flow_details", Integer.class));
            }
            case "disbursement" -> r.andExpect(jsonPath("$.length()").value(0));
            default -> r.andExpect(jsonPath("$.monthlyCashFlows.length()").value(0))
                    .andExpect(num("$.totalCapital", "123")).andExpect(num("$.totalLiability", "456"));
        }
    }
}
