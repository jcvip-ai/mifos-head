package org.mifos.cashflow.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.math.BigDecimal;
import java.util.Locale;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
class CashFlowApiTest {

    @Autowired
    private MockMvc mvc;

    private MvcResult call(String path, String json) throws Exception {
        return mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(json)).andReturn();
    }

    private static BigDecimal num(MvcResult result, String path) throws Exception {
        Object value = JsonPath.read(result.getResponse().getContentAsString(), path);
        return new BigDecimal(value.toString());
    }

    private static String month(String dateTime, String revenue, String expenses) {
        return "{\"dateTime\":\"" + dateTime + "\",\"revenue\":" + revenue + ",\"expenses\":" + expenses + "}";
    }

    private static String validateBody(String months) {
        return "{\"monthlyCashFlows\":[" + months + "],\"captureCapitalLiabilityInfo\":false}";
    }

    @Test
    @DisplayName("TC-CF-037 code = expense，args = (January, 2010)；message 含 \"January 2010\"，不含 \"2,010\"")
    void messageEnglishMonthPlainYear() throws Exception {
        Locale original = Locale.getDefault();
        Locale.setDefault(Locale.forLanguageTag("zh-TW"));
        try {
            mvc.perform(post("/api/cashflow/validate").contentType(MediaType.APPLICATION_JSON)
                            .content(validateBody(month("2010-01-01T01:01:01.001", "100", "null"))))
                    .andExpect(status().isUnprocessableEntity())
                    .andExpect(jsonPath("$.errors[0].code").value("CashFlowForm.monthlyCashFlows.expense"))
                    .andExpect(jsonPath("$.errors[0].args[0]").value("January"))
                    .andExpect(jsonPath("$.errors[0].args[1]").value("2010"))
                    .andExpect(jsonPath("$.errors[0].message").value(org.hamcrest.Matchers.containsString("January 2010")))
                    .andExpect(jsonPath("$.errors[0].message").value(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("2,010"))));
        } finally {
            Locale.setDefault(original);
        }
    }

    @Test
    @DisplayName("TC-CF-039 (a) HTTP 422 errors=[revenue(May,2012)]；(b) HTTP 200 totalExpenses = 10、totalRevenues = 100")
    void validateReturns422Or200() throws Exception {
        mvc.perform(post("/api/cashflow/validate").contentType(MediaType.APPLICATION_JSON)
                        .content(validateBody(month("2012-05-01T01:01:01.001", "null", "10"))))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.errors.length()").value(1))
                .andExpect(jsonPath("$.errors[0].code").value("CashFlowForm.monthlyCashFlows.revenue"))
                .andExpect(jsonPath("$.errors[0].args[0]").value("May"))
                .andExpect(jsonPath("$.errors[0].args[1]").value("2012"))
                .andExpect(jsonPath("$.errors[0].message").isNotEmpty());

        MvcResult ok = call("/api/cashflow/validate", validateBody(month("2012-05-01T01:01:01.001", "100", "10")));
        assertThat(ok.getResponse().getStatus()).isEqualTo(200);
        assertThat(num(ok, "$.totalExpenses")).isEqualByComparingTo("10");
        assertThat(num(ok, "$.totalRevenues")).isEqualByComparingTo("100");
        assertThat((java.util.List<?>) JsonPath.read(ok.getResponse().getContentAsString(), "$.errors")).isEmpty();
    }

    @Test
    @DisplayName("TC-CF-040 startMonth 0、13 與儲存 dateTime = null 皆回 HTTP 400，含 INVALID_REQUEST 並指出欄位")
    void invalidRequestReturns400() throws Exception {
        for (int bad : new int[] {0, 13}) {
            mvc.perform(post("/api/cashflow/forms").contentType(MediaType.APPLICATION_JSON)
                            .content("{\"startYear\":2012,\"startMonth\":" + bad + ",\"numberOfMonths\":3}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors[0].code").value("INVALID_REQUEST"))
                    .andExpect(jsonPath("$.errors[0].field").value("startMonth"));
        }
        mvc.perform(post("/api/cashflow").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"monthlyCashFlows\":[{\"revenue\":1,\"expenses\":2}]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.errors[0].field").value(org.hamcrest.Matchers.containsString("dateTime")));
    }

    @Test
    @DisplayName("TC-CF-041 貸款額 null → HTTP 400，errors 含 INVALID_REQUEST 並指出 loanAmount")
    void nullLoanAmountReturns400() throws Exception {
        mvc.perform(post("/api/cashflow/loan-details").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"disbursementDate\":\"2012-03-15\",\"loanAmount\":null,\"monthlyCashFlows\":["
                                + month("2012-03-01T01:01:01.001", "100", "10") + "]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.errors[0].field").value("loanAmount"));
    }

    @Test
    @DisplayName("TC-CF-042 六類端點皆不回 404 或 405；GET 回傳與儲存相同的內容")
    void allEndpointsMapped() throws Exception {
        MvcResult boundary = call("/api/cashflow/boundaries",
                "{\"firstInstallmentDate\":\"2009-12-31\",\"lastInstallmentDate\":\"2009-12-31\"}");
        assertThat(boundary.getResponse().getStatus()).isEqualTo(200);
        assertThat(num(boundary, "$.month")).isEqualByComparingTo("11");
        assertThat(num(boundary, "$.year")).isEqualByComparingTo("2009");
        assertThat(num(boundary, "$.numberOfMonths")).isEqualByComparingTo("3");

        MvcResult form = call("/api/cashflow/forms", "{\"startYear\":2012,\"startMonth\":12,\"numberOfMonths\":3}");
        assertThat(form.getResponse().getStatus()).isEqualTo(200);
        assertThat(num(form, "$.monthlyCashFlows.length()")).isEqualByComparingTo("3");
        assertThat(num(form, "$.totalCapital")).isEqualByComparingTo("0");

        MvcResult validate = call("/api/cashflow/validate", validateBody(month("2012-05-01T01:01:01.001", "100", "10")));
        assertThat(validate.getResponse().getStatus()).isNotIn(404, 405);

        MvcResult saved = call("/api/cashflow", "{\"totalCapital\":123,\"totalLiability\":456,\"monthlyCashFlows\":["
                + "{\"dateTime\":\"2012-05-01T00:00:00\",\"revenue\":12,\"expenses\":13,\"notes\":\"n\"}]}");
        assertThat(saved.getResponse().getStatus()).isEqualTo(201);
        int id = JsonPath.read(saved.getResponse().getContentAsString(), "$.id");
        MvcResult fetched = mvc.perform(get("/api/cashflow/" + id)).andReturn();
        assertThat(fetched.getResponse().getStatus()).isEqualTo(200);
        assertThat(num(fetched, "$.id")).isEqualByComparingTo(String.valueOf(id));
        assertThat(num(fetched, "$.totalCapital")).isEqualByComparingTo("123");
        assertThat(num(fetched, "$.totalLiability")).isEqualByComparingTo("456");
        assertThat(num(fetched, "$.monthlyCashFlows[0].revenue")).isEqualByComparingTo("12");
        assertThat(num(fetched, "$.monthlyCashFlows[0].expenses")).isEqualByComparingTo("13");
        String body = fetched.getResponse().getContentAsString();
        assertThat((String) JsonPath.read(body, "$.monthlyCashFlows[0].dateTime")).startsWith("2012-05-01T00:00");
        assertThat((String) JsonPath.read(body, "$.monthlyCashFlows[0].notes")).isEqualTo("n");

        MvcResult loan = call("/api/cashflow/loan-details", "{\"disbursementDate\":\"2012-03-15\",\"loanAmount\":1000,"
                + "\"monthlyCashFlows\":[" + month("2012-03-01T01:01:01.001", "100", "10") + "]}");
        assertThat(loan.getResponse().getStatus()).isEqualTo(200);
        assertThat(num(loan, "$.monthlyCashFlows[0].revenue")).isEqualByComparingTo("1100");

        MvcResult account = call("/api/cashflow/loan-account", "{\"totalCapital\":500,\"totalLiability\":20,"
                + "\"monthlyCashFlows\":[" + month("2012-05-01T01:01:01.001", "100", "10") + "]}");
        assertThat(account.getResponse().getStatus()).isEqualTo(200);
        assertThat(num(account, "$.monthlyCashFlows[0].cumulativeCashFlow")).isEqualByComparingTo("90");
        assertThat(num(account, "$.totalCapital")).isEqualByComparingTo("500");
    }
}
