package org.mifos.cashflow.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mifos.cashflow.web.ApiSupport.*;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CashFlowErrorModelApiTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void clean() {
        jdbc.execute("delete from monthly_cash_flow_details");
        jdbc.execute("delete from cash_flow");
    }

    @ParameterizedTest(name = "case {0}")
    @ValueSource(strings = {"a", "b", "c"})
    @DisplayName("TC-CF-052 錯誤代碼、參數順序與已代入的 message")
    @Tag("FR18") @Tag("FR18.1") @Tag("BR-CF-024")
    void tc052(String c) throws Exception {
        switch (c) {
            case "a" -> {
                String res = post(mvc, VALIDATE, v("true", list(mn("2012-01", "null", "null", text(301))),
                        null, null, null, null), 422);
                errors(res, e(EXP, "January", "2012"), e(REV, "January", "2012"), e(NOTES, "January", "2012"),
                        e(CAPN), e(LIABN));
            }
            case "b" -> {
                String res = post(mvc, VALIDATE, v("true", list(m("2012-01", "5", "10")), "0", "-1", null, null), 422);
                errors(res, e(CUM, "January", "2012"), e(CAP0), e(LIABNEG));
                for (int i = 0; i < 3; i++) {
                    String msg = message(res, i);
                    assertFalse(msg.isEmpty());
                    assertFalse(msg.contains("{"), msg);
                    assertTrue(msg.endsWith("."), msg);
                }
            }
            default -> {
                String res = post(mvc, VALIDATE, v("true", "[]", "100", "5", "1000", "1000"), 422);
                errors(res, e(IND, "1005.0", "1000.0"));
                String msg = message(res, 0);
                assertTrue(msg.startsWith("Indebtedness rate of the client is "), msg);
                assertTrue(msg.contains(" % which is greater than allowed value of "), msg);
                assertTrue(msg.endsWith(" %."), msg);
            }
        }
    }

    @ParameterizedTest(name = "case {0}")
    @ValueSource(strings = {"a", "b"})
    @DisplayName("TC-CF-053 成功回 totals；失敗回 errors[0] 含 code、args、message")
    @Tag("FR18.2") @Tag("BR-CF-005") @Tag("BR-CF-024")
    void tc053(String c) throws Exception {
        if (c.equals("a")) {
            totals(post(mvc, VALIDATE, v("false", list(m("2012-01", "100", "40")), null, null, null, null), 200),
                    "40", "100");
        } else {
            String res = post(mvc, VALIDATE, v("false", list(m("2012-01", "null", "40")), null, null, null, null), 422);
            errors(res, e(REV, "January", "2012"));
            assertEquals("Please specify revenue for January 2012.", message(res, 0));
        }
    }

    @ParameterizedTest(name = "case {0}")
    @ValueSource(strings = {"a", "b", "c", "d", "e", "f", "g", "h"})
    @DisplayName("TC-CF-054 結構錯誤 → 400，errors 恰 1 則 BAD")
    @Tag("FR20") @Tag("FR18.3") @Tag("BR-CF-004") @Tag("BR-CF-016") @Tag("BR-CF-017")
    void tc054(String c) throws Exception {
        switch (c) {
            case "a" -> bad(mvc, VALIDATE, "{");
            case "b" -> bad(mvc, VALIDATE, null);
            case "c" -> bad(mvc, MONTHS, obj("startMonth", "1", "numberOfMonths", "3"));
            case "d" -> bad(mvc, BOUNDARIES, obj("firstDueDate", "\"2009/12/01\"", "lastDueDate", "\"2009-12-31\""));
            case "e" -> bad(mvc, MONTHS, obj("startYear", "2012", "startMonth", "1", "numberOfMonths", "\"abc\""));
            case "f" -> bad(mvc, VALIDATE, v("false", list(obj("revenue", "1", "expense", "1")), null, null, null, null));
            case "g" -> bad(mvc, BOUNDARIES, obj("firstDueDate", "\"2009-12-01\""));
            default -> bad(mvc, VALIDATE, v("false", "[null]", null, null, null, null));
        }
    }

    @Test
    @DisplayName("TC-CF-055 無流程狀態：無 Set-Cookie、無 session，沒有 capture／cancel 端點")
    @Tag("FR19") @Tag("BR-CF-026")
    void tc055() throws Exception {
        MvcResult r = call(mvc, VALIDATE, v("false", list(m("2012-01", "100", "40")), null, null, null, null));
        assertEquals(200, r.getResponse().getStatus());
        assertNull(r.getResponse().getHeader("Set-Cookie"));
        assertNull(r.getRequest().getSession(false));
        assertEquals(404, call(mvc, "/api/cashflow/capture", "{}").getResponse().getStatus());
        assertEquals(404, call(mvc, "/api/cashflow/cancel", "{}").getResponse().getStatus());
        assertEquals("Invalid request.", JsonPath.read(post(mvc, VALIDATE, "{", 400), "$.errors[0].message"));
    }
}
