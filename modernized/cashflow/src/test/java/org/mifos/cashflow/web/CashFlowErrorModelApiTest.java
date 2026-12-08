package org.mifos.cashflow.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CashFlowErrorModelApiTest {
    private static final String BAD = "cashFlow.request.invalid";
    private static final String VALIDATE = "/api/cashflow/validate";
    private static final String JAN = "{\"month\":\"2012-01-01\"";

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

    private static void err(ResultActions r, int i, String code, String... args) throws Exception {
        String p = "$.errors[" + i + "]";
        r.andExpect(jsonPath(p + ".code").value(code)).andExpect(jsonPath(p + ".args.length()").value(args.length));
        for (int k = 0; k < args.length; k++) {
            r.andExpect(jsonPath(p + ".args[" + k + "]").value(args[k]));
        }
    }

    private static String message(ResultActions r, int i) throws Exception {
        return JsonPath.read(r.andReturn().getResponse().getContentAsString(), "$.errors[" + i + "].message");
    }

    private static String body(String flag, String months, String cap, String liab, String loan, String ratio) {
        return "{\"captureCapitalLiabilityInfo\":" + flag + ",\"monthlyCashFlows\":" + months + ",\"totalCapital\":"
                + cap + ",\"totalLiability\":" + liab + ",\"loanAmount\":" + loan + ",\"indebtednessRatio\":" + ratio
                + "}";
    }

    @Test @Tag("FR18") @Tag("FR18.1") @Tag("BR-CF-024")
    @DisplayName("TC-CF-052 error codes, argument order and message texts")
    void tc052() throws Exception {
        String longNotes = "\"" + "x".repeat(301) + "\"";
        ResultActions a = post(VALIDATE, body("true", "[" + JAN + ",\"notes\":" + longNotes + "}]", "null", "null",
                "null", "null")).andExpect(status().is(422)).andExpect(jsonPath("$.errors.length()").value(5));
        err(a, 0, "CashFlowForm.monthlyCashFlows.expense", "January", "2012");
        err(a, 1, "CashFlowForm.monthlyCashFlows.revenue", "January", "2012");
        err(a, 2, "CashFlowForm.monthlyCashFlows.notes", "January", "2012");
        err(a, 3, "cashFlowForm.totalCapital.should.not.be.empty");
        err(a, 4, "cashFlowForm.totalLiability.should.not.be.empty");

        ResultActions b = post(VALIDATE, body("true", "[" + JAN + ",\"revenue\":5,\"expense\":10}]", "0", "-1", "null",
                "null")).andExpect(status().is(422)).andExpect(jsonPath("$.errors.length()").value(3));
        err(b, 0, "cashFlowForm.cumulativeCashFlow.should.be.greater.than.zero", "January", "2012");
        err(b, 1, "cashFlowForm.totalCapital.should.be.greater.than.zero");
        err(b, 2, "cashFlowForm.totalLiability.should.be.non.negative");
        for (int i = 0; i < 3; i++) {
            String m = message(b, i);
            assertFalse(m.isEmpty());
            assertFalse(m.contains("{"), m);
            assertTrue(m.endsWith("."), m);
        }

        ResultActions c = post(VALIDATE, body("true", "[]", "100", "5", "1000", "1000")).andExpect(status().is(422));
        String m = message(c, 0);
        assertTrue(m.startsWith("Indebtedness rate of the client is "), m);
        assertTrue(m.contains(" % which is greater than allowed value of "), m);
        assertTrue(m.endsWith(" %."), m);
    }

    @Test @Tag("FR18.2") @Tag("BR-CF-005") @Tag("BR-CF-024")
    @DisplayName("TC-CF-053 validation result is 200 with totals or 422 with errors")
    void tc053() throws Exception {
        post(VALIDATE, body("false", "[" + JAN + ",\"revenue\":100,\"expense\":40}]", "null", "null", "null", "null"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalExpenses").value(40))
                .andExpect(jsonPath("$.totalRevenues").value(100));
        ResultActions b = post(VALIDATE, body("false", "[" + JAN + ",\"revenue\":null,\"expense\":40}]", "null",
                "null", "null", "null")).andExpect(status().is(422));
        err(b, 0, "CashFlowForm.monthlyCashFlows.revenue", "January", "2012");
        b.andExpect(jsonPath("$.errors[0].message").value("Please specify revenue for January 2012."));
    }

    private void bad(ResultActions r) throws Exception {
        r.andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.length()").value(1))
                .andExpect(jsonPath("$.errors[0].code").value(BAD));
    }

    @Test @Tag("FR20") @Tag("FR18.3") @Tag("BR-CF-004") @Tag("BR-CF-016") @Tag("BR-CF-017")
    @DisplayName("TC-CF-054 invalid requests are 400 with a single error")
    void tc054() throws Exception {
        bad(post(VALIDATE, "{"));
        bad(mvc.perform(MockMvcRequestBuilders.post(VALIDATE).contentType(MediaType.APPLICATION_JSON)));
        bad(post("/api/cashflow/months", "{\"startMonth\":1,\"numberOfMonths\":3}"));
        bad(post("/api/cashflow/boundaries", "{\"firstDueDate\":\"2009/12/01\",\"lastDueDate\":\"2009-12-31\"}"));
        bad(post("/api/cashflow/months", "{\"startYear\":2012,\"startMonth\":1,\"numberOfMonths\":\"abc\"}"));
        bad(post(VALIDATE, "{\"monthlyCashFlows\":[{\"revenue\":1,\"expense\":1}]}"));
        bad(post("/api/cashflow/boundaries", "{\"firstDueDate\":\"2009-12-01\"}"));
        bad(post(VALIDATE, "{\"monthlyCashFlows\":[null]}"));
    }

    @Test @Tag("FR19") @Tag("BR-CF-026")
    @DisplayName("TC-CF-055 no session state and no capture or cancel events")
    void tc055() throws Exception {
        MvcResult result = post(VALIDATE, body("false", "[" + JAN + ",\"revenue\":100,\"expense\":40}]", "null",
                "null", "null", "null")).andExpect(status().isOk()).andReturn();
        assertNull(result.getResponse().getHeader("Set-Cookie"));
        assertNull(result.getRequest().getSession(false));
        assertEquals(0, new BigDecimal(JsonPath.read(result.getResponse().getContentAsString(), "$.totalExpenses")
                .toString()).compareTo(new BigDecimal("40")));
        post("/api/cashflow/capture", "{}").andExpect(status().isNotFound());
        post("/api/cashflow/cancel", "{}").andExpect(status().isNotFound());
    }
}
