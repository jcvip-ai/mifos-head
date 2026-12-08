package org.mifos.cashflow.web;

import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** 共用的 REST 測試基底：送 JSON、讀回 JsonNode。 */
@SpringBootTest
@AutoConfigureMockMvc
abstract class ApiTestBase {

    static final String BASE = "/api/cash-flow";
    static final JsonMapper JSON = JsonMapper.builder().build();

    @Autowired
    protected MockMvc mvc;

    protected MvcResult post(String path, String body) throws Exception {
        return mvc.perform(MockMvcRequestBuilders.post(path).contentType(MediaType.APPLICATION_JSON).content(body))
                .andReturn();
    }

    protected static int status(MvcResult r) {
        return r.getResponse().getStatus();
    }

    protected static JsonNode body(MvcResult r) throws Exception {
        return JSON.readTree(r.getResponse().getContentAsString());
    }

    protected static java.math.BigDecimal dec(JsonNode n, String pointer) {
        return n.at(pointer).decimalValue();
    }

    protected static String month(String date, Object revenue, Object expense) {
        return "{\"month\":\"" + date + "\",\"revenue\":" + revenue + ",\"expense\":" + expense + "}";
    }

    protected static String monthWithNotes(String date, Object revenue, Object expense, String notes) {
        String n = notes == null ? "null" : "\"" + notes + "\"";
        return "{\"month\":\"" + date + "\",\"revenue\":" + revenue + ",\"expense\":" + expense + ",\"notes\":" + n + "}";
    }

    protected static String arr(String... items) {
        return "[" + String.join(",", items) + "]";
    }

    /** OP5 表單本體；months 為 null 表示缺省。 */
    protected static String form(String months, Object flag, Object loan, Object ratio, Object capital, Object liability) {
        return "{\"monthlyCashFlows\":" + months + ",\"captureCapitalLiabilityInfo\":" + flag
                + ",\"loanAmount\":" + loan + ",\"indebtednessRatio\":" + ratio
                + ",\"totalCapital\":" + capital + ",\"totalLiability\":" + liability + "}";
    }

    protected MvcResult validate(String body) throws Exception {
        return post(BASE + "/validation", body);
    }

    protected static List<String> codes(JsonNode body) {
        List<String> out = new ArrayList<>();
        body.get("errors").forEach(e -> out.add(e.get("code").asString()));
        return out;
    }
}
