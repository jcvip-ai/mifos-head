package org.mifos.cashflow.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mifos.cashflow.web.ApiSupport.*;

import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CashFlowCalculationApiTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void clean() {
        jdbc.execute("delete from monthly_cash_flow_details");
        jdbc.execute("delete from cash_flow");
    }

    private static String repay(String rev, String exp, String loan, String inst) {
        return obj("totalRevenues", rev, "totalExpenses", exp, "loanAmount", loan, "installmentTotal", inst);
    }

    private static String loanCf(String months, String cap, String liab) {
        return obj("monthlyCashFlows", months, "totalCapital", cap, "totalLiability", liab);
    }

    private static String disburse(String date, String loan, String months) {
        return obj("disbursementDate", "\"" + date + "\"", "loanAmount", loan, "monthlyCashFlows", months);
    }

    private void row(String res, int i, String month, String rev, String exp, String cum) {
        assertEquals(month, str(res, "$[" + i + "].month"));
        assertNum(rev, res, "$[" + i + "].revenue");
        assertNum(exp, res, "$[" + i + "].expense");
        assertNum(cum, res, "$[" + i + "].cumulativeCashFlow");
    }

    @Test
    @DisplayName("TC-CF-036 OP6[55;76;1000;60] → 1631.67")
    @Tag("FR15") @Tag("BR-CF-016")
    void tc036() throws Exception {
        assertNum("1631.67", post(mvc, REPAY, repay("55", "76", "1000", "60"), 200), "$.repaymentCapacity");
    }

    @ParameterizedTest(name = "case {0}")
    @ValueSource(strings = {"a", "b"})
    @DisplayName("TC-CF-037 還款能力 HALF_UP 與負值")
    @Tag("FR15") @Tag("BR-CF-016")
    void tc037(String c) throws Exception {
        if (c.equals("a")) {
            assertNum("0.63", post(mvc, REPAY, repay("0", "0", "1", "160"), 200), "$.repaymentCapacity");
        } else {
            assertNum("-50.00", post(mvc, REPAY, repay("10", "30", "0", "40"), 200), "$.repaymentCapacity");
        }
    }

    @ParameterizedTest(name = "case {0}")
    @ValueSource(strings = {"a", "b", "c", "d", "e"})
    @DisplayName("TC-CF-038 還款能力輸入無效 → 400")
    @Tag("FR15.1") @Tag("BR-CF-016")
    void tc038(String c) throws Exception {
        String body = switch (c) {
            case "a" -> repay("null", "76", "1000", "60");
            case "b" -> repay("55", null, "1000", "60");
            case "c" -> repay("55", "76", "null", "60");
            case "d" -> repay("55", "76", "1000", "null");
            default -> repay("55", "76", "1000", "0");
        };
        bad(mvc, REPAY, body);
    }

    @Test
    @DisplayName("TC-CF-039 OP8 轉換：累計 0、−11，帶入總資本與總負債")
    @Tag("FR17") @Tag("BR-CF-020")
    void tc039() throws Exception {
        String res = post(mvc, LOAN_CF, loanCf(list(mn("2012-01", "12", "12", "\"a\""), mn("2012-02", "23", "34", "\"b\"")),
                "123", "456"), 200);
        assertEquals(2, size(res, "$.monthlyCashFlows"));
        assertEquals("2012-01-01", str(res, "$.monthlyCashFlows[0].month"));
        assertNum("0", res, "$.monthlyCashFlows[0].cumulativeCashFlow");
        assertEquals("a", str(res, "$.monthlyCashFlows[0].notes"));
        assertNum("12", res, "$.monthlyCashFlows[0].revenue");
        assertNum("12", res, "$.monthlyCashFlows[0].expense");
        assertEquals("2012-02-01", str(res, "$.monthlyCashFlows[1].month"));
        assertNum("-11", res, "$.monthlyCashFlows[1].cumulativeCashFlow");
        assertEquals("b", str(res, "$.monthlyCashFlows[1].notes"));
        assertNum("23", res, "$.monthlyCashFlows[1].revenue");
        assertNum("34", res, "$.monthlyCashFlows[1].expense");
        assertNum("123", res, "$.totalCapital");
        assertNum("456", res, "$.totalLiability");
    }

    @ParameterizedTest(name = "case {0}")
    @ValueSource(strings = {"a", "b"})
    @DisplayName("TC-CF-040 累計與清單順序無關")
    @Tag("FR5") @Tag("BR-CF-004")
    void tc040(String c) throws Exception {
        String may = m("2012-05", "12", "13");
        String jun = m("2012-06", "120", "12");
        String jul = m("2012-07", "1", "108");
        boolean a = c.equals("a");
        String res = post(mvc, LOAN_CF, loanCf(a ? list(may, jun, jul) : list(jul, may, jun), null, null), 200);
        String[] cums = a ? new String[] {"-1", "107", "0"} : new String[] {"0", "-1", "107"};
        for (int i = 0; i < 3; i++) {
            assertNum(cums[i], res, "$.monthlyCashFlows[" + i + "].cumulativeCashFlow");
        }
    }

    @ParameterizedTest(name = "case {0}")
    @ValueSource(strings = {"a", "b"})
    @DisplayName("TC-CF-041 OP8 月份有 null → 400")
    @Tag("FR5.1") @Tag("BR-CF-004")
    void tc041(String c) throws Exception {
        bad(mvc, LOAN_CF, loanCf(list(c.equals("a") ? m("2012-01", "12", "null") : m("2012-01", "null", "12")), null, null));
    }

    @Test
    @DisplayName("TC-CF-042 撥款調整：02 revenue 1070、累計 1100；03 累計 1250")
    @Tag("FR16") @Tag("BR-CF-017")
    void tc042() throws Exception {
        String res = post(mvc, DISBURSE, disburse("2012-02-15", "1000",
                list(m("2012-01", "100", "40"), m("2012-02", "70", "30"), m("2012-03", "200", "50"))), 200);
        row(res, 0, "2012-01-01", "100", "40", "60");
        row(res, 1, "2012-02-01", "1070", "30", "1100");
        row(res, 2, "2012-03-01", "200", "50", "1250");
    }

    @Test
    @DisplayName("TC-CF-043 撥款月 revenue null 當 0：02 revenue 1000、累計 1030；03 累計 1180")
    @Tag("FR16.1") @Tag("BR-CF-017")
    void tc043() throws Exception {
        String res = post(mvc, DISBURSE, disburse("2012-02-15", "1000",
                list(m("2012-01", "100", "40"), m("2012-02", "null", "30"), m("2012-03", "200", "50"))), 200);
        row(res, 0, "2012-01-01", "100", "40", "60");
        row(res, 1, "2012-02-01", "1000", "30", "1030");
        row(res, 2, "2012-03-01", "200", "50", "1180");
    }

    @Test
    @DisplayName("TC-CF-044 清單無撥款月：03 revenue 不變、累計 1150")
    @Tag("FR16.1") @Tag("BR-CF-017")
    void tc044() throws Exception {
        String res = post(mvc, DISBURSE, disburse("2012-02-15", "1000", list(m("2012-03", "200", "50"))), 200);
        assertEquals(1, size(res, "$"));
        row(res, 0, "2012-03-01", "200", "50", "1150");
    }

    @ParameterizedTest(name = "case {0}")
    @ValueSource(strings = {"a", "b", "c"})
    @DisplayName("TC-CF-045 撥款月以外的 null → 400")
    @Tag("FR5.1") @Tag("BR-CF-004") @Tag("BR-CF-017")
    void tc045(String c) throws Exception {
        String months = switch (c) {
            case "a" -> list(m("2012-01", "null", "40"), m("2012-02", "70", "30"));
            case "b" -> list(m("2012-01", "100", "40"), m("2012-02", "70", "null"));
            default -> list(m("2012-01", "100", "40"), m("2012-02", "70", "30"), m("2012-03", "null", "50"));
        };
        bad(mvc, DISBURSE, disburse("2012-02-15", "1000", months));
    }

    @Test
    @DisplayName("TC-CF-046 撥款月命中但 loanAmount null → 400")
    @Tag("FR16.2") @Tag("BR-CF-017")
    void tc046() throws Exception {
        bad(mvc, DISBURSE, disburse("2012-02-15", "null", list(m("2012-01", "100", "40"), m("2012-02", "70", "30"))));
    }

    @ParameterizedTest(name = "case {0}")
    @ValueSource(strings = {"a", "b"})
    @DisplayName("TC-CF-059 OP7 loanAmount null 的邊界")
    @Tag("BR4.5")
    void tc059(String c) throws Exception {
        if (c.equals("a")) {
            bad(mvc, DISBURSE, disburse("2012-02-15", "null", list(m("2012-03", "200", "50"))));
        } else {
            String res = post(mvc, DISBURSE, disburse("2012-02-15", "null", list(m("2012-01", "100", "40"))), 200);
            assertEquals(1, size(res, "$"));
            row(res, 0, "2012-01-01", "100", "40", "60");
        }
    }

    static Stream<Arguments> table2() {
        Stream.Builder<Arguments> b = Stream.builder();
        for (String op : new String[] {"OP5", "OP7", "OP8"}) {
            for (String state : new String[] {"ABSENT", "NULL", "EMPTY", "ELEMENT_NULL"}) {
                b.add(Arguments.of(op, state));
            }
        }
        return b.build();
    }

    @ParameterizedTest(name = "{0} × {1}")
    @MethodSource("table2")
    @DisplayName("TC-CF-061 OP5／OP7／OP8 × 明細缺席／null／空清單／元素 null")
    @Tag("BR2.10") @Tag("BR5.1") @Tag("BR4.4") @Tag("BR4.6") @Tag("BR6.3")
    void tc061(String op, String state) throws Exception {
        String months = switch (state) {
            case "ABSENT" -> null;
            case "NULL" -> "null";
            case "EMPTY" -> "[]";
            default -> "[null]";
        };
        switch (op) {
            case "OP5" -> {
                String body = obj("totalCapital", "100", "totalLiability", "5", "monthlyCashFlows", months);
                if (state.equals("ELEMENT_NULL")) {
                    bad(mvc, SAVE, body);
                    assertEquals(0, jdbc.queryForObject("select count(*) from cash_flow", Integer.class));
                } else {
                    String res = post(mvc, SAVE, body, 200);
                    assertEquals(1, jdbc.queryForObject("select count(*) from cash_flow", Integer.class));
                    assertEquals(0, jdbc.queryForObject("select count(*) from monthly_cash_flow_details", Integer.class));
                    assertNull(jdbc.queryForObject("select capital from cash_flow", java.math.BigDecimal.class));
                    assertNull(jdbc.queryForObject("select liability from cash_flow", java.math.BigDecimal.class));
                    assertNum(String.valueOf(jdbc.queryForObject("select id from cash_flow", Long.class)), res, "$.id");
                }
            }
            case "OP7" -> {
                String body = disburse("2012-02-15", null, months);
                if (state.equals("ELEMENT_NULL")) {
                    bad(mvc, DISBURSE, body);
                } else {
                    assertEquals(0, size(post(mvc, DISBURSE, body, 200), "$"));
                }
            }
            default -> {
                String body = loanCf(months, "123", "456");
                if (state.equals("ELEMENT_NULL")) {
                    bad(mvc, LOAN_CF, body);
                } else {
                    String res = post(mvc, LOAN_CF, body, 200);
                    assertEquals(0, size(res, "$.monthlyCashFlows"));
                    assertNum("123", res, "$.totalCapital");
                    assertNum("456", res, "$.totalLiability");
                }
            }
        }
    }
}
