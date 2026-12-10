package org.mifos.cashflow.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mifos.cashflow.web.ApiSupport.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CashFlowPeriodApiTest {

    @Autowired
    private MockMvc mvc;

    private static String dates(String first, String last) {
        return "{\"firstDueDate\":\"" + first + "\",\"lastDueDate\":\"" + last + "\"}";
    }

    private static String months(String year, String month, String n) {
        return obj("startYear", year, "startMonth", month, "numberOfMonths", n);
    }

    private void boundary(String first, String last, int startMonth, int startYear, int n) throws Exception {
        String res = post(mvc, BOUNDARIES, dates(first, last), 200);
        assertNum("" + startMonth, res, "$.startMonth");
        assertNum("" + startYear, res, "$.startYear");
        assertNum("" + n, res, "$.numberOfMonths");
    }

    @Test
    @DisplayName("TC-CF-001 OP2[2009-12-31;2009-12-31] → (11,2009,3)")
    @Tag("FR2") @Tag("BR-CF-002")
    void tc001() throws Exception {
        boundary("2009-12-31", "2009-12-31", 11, 2009, 3);
    }

    @Test
    @DisplayName("TC-CF-002 OP2[2009-12-01;2009-12-31] → (11,2009,3)")
    @Tag("FR2") @Tag("BR-CF-002")
    void tc002() throws Exception {
        boundary("2009-12-01", "2009-12-31", 11, 2009, 3);
    }

    @Test
    @DisplayName("TC-CF-003 OP2[2009-12-01;2010-01-01] → (11,2009,4)")
    @Tag("FR2") @Tag("BR-CF-002")
    void tc003() throws Exception {
        boundary("2009-12-01", "2010-01-01", 11, 2009, 4);
    }

    @Test
    @DisplayName("TC-CF-004 OP2[2009-12-01;2010-01-31] → (11,2009,4)")
    @Tag("FR2") @Tag("BR-CF-002")
    void tc004() throws Exception {
        boundary("2009-12-01", "2010-01-31", 11, 2009, 4);
    }

    @Test
    @DisplayName("TC-CF-005 OP2[2009-12-31;2010-01-07] → (11,2009,4)")
    @Tag("FR2") @Tag("BR-CF-002")
    void tc005() throws Exception {
        boundary("2009-12-31", "2010-01-07", 11, 2009, 4);
    }

    @Test
    @DisplayName("TC-CF-006 OP1[2012;12;3] → 3 筆 2012-12-01、2013-01-01、2013-02-01")
    @Tag("FR1") @Tag("BR-CF-001")
    void tc006() throws Exception {
        String res = post(mvc, MONTHS, months("2012", "12", "3"), 200);
        assertEquals(3, size(res, "$"));
        assertEquals("2012-12-01", str(res, "$[0].month"));
        assertEquals("2013-01-01", str(res, "$[1].month"));
        assertEquals("2013-02-01", str(res, "$[2].month"));
    }

    @Test
    @DisplayName("TC-CF-007 OP3[2012;1;12;loan 1234;ratio 12;f true] → 明細同 OP1[2012;1;12]")
    @Tag("FR3") @Tag("BR-CF-019")
    void tc007() throws Exception {
        String expected = post(mvc, MONTHS, months("2012", "1", "12"), 200);
        String res = post(mvc, BY_MONTHS, obj("startYear", "2012", "startMonth", "1", "numberOfMonths", "12",
                "loanAmount", "1234", "indebtednessRatio", "12", "captureCapitalLiabilityInfo", "true"), 200);
        assertEquals(12, size(res, "$.monthlyCashFlows"));
        for (int i = 0; i < 12; i++) {
            assertEquals(str(expected, "$[" + i + "].month"), str(res, "$.monthlyCashFlows[" + i + "].month"));
        }
        assertEquals("2012-01-01", str(res, "$.monthlyCashFlows[0].month"));
        assertEquals("2012-12-01", str(res, "$.monthlyCashFlows[11].month"));
        assertNum("1234", res, "$.loanAmount");
        assertEquals(12.0, num(res, "$.indebtednessRatio").doubleValue());
        assertEquals(Boolean.TRUE, com.jayway.jsonpath.JsonPath.read(res, "$.captureCapitalLiabilityInfo"));
    }

    @Test
    @DisplayName("TC-CF-008 OP1[2012;12;3] 每筆 revenue、expense、notes 皆 null，月份為純日期")
    @Tag("FR1") @Tag("BR-CF-001")
    void tc008() throws Exception {
        String res = post(mvc, MONTHS, months("2012", "12", "3"), 200);
        for (int i = 0; i < 3; i++) {
            assertTrue(absent(res, "$[" + i + "].revenue"));
            assertTrue(absent(res, "$[" + i + "].expense"));
            assertTrue(absent(res, "$[" + i + "].notes"));
        }
        assertEquals("2012-12-01", str(res, "$[0].month"));
    }

    @ParameterizedTest(name = "numberOfMonths={0} → {1} 筆")
    @CsvSource({"0,0", "-1,0", "2.5,3"})
    @DisplayName("TC-CF-009 OP1[2012;12;n] 的筆數")
    @Tag("FR1") @Tag("BR-CF-001")
    void tc009(String n, int expected) throws Exception {
        String res = post(mvc, MONTHS, months("2012", "12", n), 200);
        assertEquals(expected, size(res, "$"));
        if (expected == 3) {
            assertEquals("2012-12-01", str(res, "$[0].month"));
            assertEquals("2013-01-01", str(res, "$[1].month"));
            assertEquals("2013-02-01", str(res, "$[2].month"));
        }
    }

    @Test
    @DisplayName("TC-CF-010 OP2[2009-12-31;2010-01-31] → (11,2009,4)")
    @Tag("FR2") @Tag("BR-CF-002")
    void tc010() throws Exception {
        boundary("2009-12-31", "2010-01-31", 11, 2009, 4);
    }

    @ParameterizedTest(name = "case {0}")
    @ValueSource(strings = {"a", "b"})
    @DisplayName("TC-CF-011 末期早於首期")
    @Tag("FR2.1") @Tag("BR-CF-002") @Tag("BR-CF-001")
    void tc011(String c) throws Exception {
        if (c.equals("a")) {
            boundary("2010-05-10", "2009-12-10", 4, 2010, -2);
        } else {
            String res = post(mvc, BY_DUE, obj("firstDueDate", "\"2010-05-10\"", "lastDueDate", "\"2009-12-10\"",
                    "captureCapitalLiabilityInfo", "true", "loanAmount", "1000", "indebtednessRatio", "12"), 200);
            assertEquals(0, size(res, "$.monthlyCashFlows"));
        }
    }

    @Test
    @DisplayName("TC-CF-012 OP3b[2009-12-31;2010-01-07;true;1000;12;repaymentCapacity 999] → 4 筆")
    @Tag("FR3.1") @Tag("BR-CF-018")
    void tc012() throws Exception {
        String res = post(mvc, BY_DUE, obj("firstDueDate", "\"2009-12-31\"", "lastDueDate", "\"2010-01-07\"",
                "captureCapitalLiabilityInfo", "true", "loanAmount", "1000", "indebtednessRatio", "12",
                "repaymentCapacity", "999"), 200);
        assertEquals(4, size(res, "$.monthlyCashFlows"));
        String[] expected = {"2009-11-01", "2009-12-01", "2010-01-01", "2010-02-01"};
        for (int i = 0; i < 4; i++) {
            assertEquals(expected[i], str(res, "$.monthlyCashFlows[" + i + "].month"));
            assertTrue(absent(res, "$.monthlyCashFlows[" + i + "].revenue"));
            assertTrue(absent(res, "$.monthlyCashFlows[" + i + "].expense"));
            assertTrue(absent(res, "$.monthlyCashFlows[" + i + "].notes"));
        }
        assertEquals(Boolean.TRUE, com.jayway.jsonpath.JsonPath.read(res, "$.captureCapitalLiabilityInfo"));
        assertNum("1000", res, "$.loanAmount");
        assertEquals(12.0, num(res, "$.indebtednessRatio").doubleValue());
        assertTrue(absent(res, "$.repaymentCapacity"));
    }

    @ParameterizedTest(name = "startMonth={0}")
    @ValueSource(strings = {"0", "13"})
    @DisplayName("TC-CF-013 OP1 起始月不在 1～12 → 400")
    @Tag("FR20.1") @Tag("BR-CF-001")
    void tc013(String month) throws Exception {
        bad(mvc, MONTHS, months("2012", month, "3"));
    }

    @ParameterizedTest(name = "case {0}")
    @ValueSource(strings = {"a", "b", "c", "d", "e"})
    @DisplayName("TC-CF-014 展開月數上限 600")
    @Tag("FR20.2") @Tag("BR-CF-001")
    void tc014(String c) throws Exception {
        switch (c) {
            case "a" -> bad(mvc, MONTHS, months("2012", "1", "601"));
            case "b" -> assertEquals(600, size(post(mvc, MONTHS, months("2012", "1", "600"), 200), "$"));
            case "c" -> bad(mvc, MONTHS, months("2012", "1", "600.5"));
            case "d" -> bad(mvc, BY_MONTHS, obj("startYear", "2012", "startMonth", "1", "numberOfMonths", "601",
                    "loanAmount", "1000", "indebtednessRatio", "12", "captureCapitalLiabilityInfo", "true"));
            default -> bad(mvc, BY_DUE, obj("firstDueDate", "\"2010-01-15\"", "lastDueDate", "\"2060-02-15\"",
                    "captureCapitalLiabilityInfo", "true", "loanAmount", "1000", "indebtednessRatio", "12"));
        }
    }

    @ParameterizedTest(name = "startMonth={0}")
    @ValueSource(strings = {"0", "13"})
    @DisplayName("TC-CF-058 OP3[2012;m;12;1234;12;true] 起始月不在 1～12 → 400")
    @Tag("BR1.3")
    void tc058(String month) throws Exception {
        bad(mvc, BY_MONTHS, obj("startYear", "2012", "startMonth", month, "numberOfMonths", "12",
                "loanAmount", "1234", "indebtednessRatio", "12", "captureCapitalLiabilityInfo", "true"));
    }

    @Test
    @DisplayName("TC-CF-062 OP1[999999999;12;3] 日期溢位 → 400，非 500")
    @Tag("BR6.3") @Tag("BR1.1")
    void tc062() throws Exception {
        bad(mvc, MONTHS, months("999999999", "12", "3"));
    }
}
