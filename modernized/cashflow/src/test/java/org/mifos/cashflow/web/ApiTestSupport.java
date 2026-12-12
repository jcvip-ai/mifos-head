package org.mifos.cashflow.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

/** Shared JSON-building and assertion helpers for the MockMvc API tests. */
abstract class ApiTestSupport {

    static final String ABSENT = "<absent>";
    static final String X = "CashFlowForm.monthlyCashFlows.expense";
    static final String R = "CashFlowForm.monthlyCashFlows.revenue";
    static final String N = "CashFlowForm.monthlyCashFlows.notes";
    static final String CUM = "cashFlowForm.cumulativeCashFlow.should.be.greater.than.zero";
    static final String CAPE = "cashFlowForm.totalCapital.should.not.be.empty";
    static final String CAP0 = "cashFlowForm.totalCapital.should.be.greater.than.zero";
    static final String LIABE = "cashFlowForm.totalLiability.should.not.be.empty";
    static final String LIABN = "cashFlowForm.totalLiability.should.be.non.negative";
    static final String IND = "cashFlowForm.indebtednessRatio.more.than.allowed";

    @Autowired
    protected MockMvc mvc;

    protected ResultActions post(String path, String body) throws Exception {
        MockHttpServletRequestBuilder b = MockMvcRequestBuilders.post(path).contentType(MediaType.APPLICATION_JSON);
        if (body != null) {
            b = b.content(body);
        }
        return mvc.perform(b);
    }

    /** Builds a JSON object from key/value pairs; value is a raw JSON literal, null means JSON null, ABSENT omits the key. */
    static String obj(String... kv) {
        List<String> parts = new ArrayList<>();
        for (int i = 0; i < kv.length; i += 2) {
            if (ABSENT.equals(kv[i + 1])) {
                continue;
            }
            parts.add("\"" + kv[i] + "\":" + (kv[i + 1] == null ? "null" : kv[i + 1]));
        }
        return "{" + String.join(",", parts) + "}";
    }

    static String q(String s) {
        return s == null ? null : "\"" + s + "\"";
    }

    static String m(String ym, String revenue, String expense) {
        return m(ym, revenue, expense, null);
    }

    static String m(String ym, String revenue, String expense, String notes) {
        return obj("month", q(ym + "-01"), "revenue", revenue, "expense", expense, "notes", q(notes));
    }

    static String arr(String... items) {
        return "[" + String.join(",", items) + "]";
    }

    static String e(String code, String... args) {
        return code + "|" + String.join(",", args);
    }

    protected static String read(ResultActions r, String path) throws Exception {
        Object v = JsonPath.read(r.andReturn().getResponse().getContentAsString(), path);
        return v == null ? null : String.valueOf(v);
    }

    protected static void assertNum(ResultActions r, String path, String expected) throws Exception {
        assertThat(new BigDecimal(read(r, path))).isEqualByComparingTo(expected);
    }

    protected static void expect400(ResultActions r) throws Exception {
        r.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.valid").value(false))
                .andExpect(jsonPath("$.errors.length()").value(1))
                .andExpect(jsonPath("$.errors[0].code").value("cashFlow.request.invalid"))
                .andExpect(jsonPath("$.errors[0].args.length()").value(0))
                .andExpect(jsonPath("$.totals").value(nullValue()));
    }

    protected static void assertErrors(ResultActions r, String... expected) throws Exception {
        List<Map<String, Object>> errors = JsonPath.read(r.andReturn().getResponse().getContentAsString(), "$.errors");
        List<String> actual = new ArrayList<>();
        for (Map<String, Object> err : errors) {
            @SuppressWarnings("unchecked")
            List<Object> args = (List<Object>) err.get("args");
            List<String> a = new ArrayList<>();
            args.forEach(x -> a.add(String.valueOf(x)));
            actual.add(err.get("code") + "|" + String.join(",", a));
        }
        assertThat(actual).containsExactly(expected);
    }

    protected static void expect422(ResultActions r, String... expected) throws Exception {
        r.andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.valid").value(false))
                .andExpect(jsonPath("$.totals").value(nullValue()));
        assertErrors(r, expected);
    }

    protected static void expectValid(ResultActions r) throws Exception {
        r.andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true))
                .andExpect(jsonPath("$.errors.length()").value(0));
    }
}
