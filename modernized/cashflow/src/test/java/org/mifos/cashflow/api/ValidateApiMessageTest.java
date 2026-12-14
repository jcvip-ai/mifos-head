package org.mifos.cashflow.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** VAT part 2: message text, structural errors of validate, and supplementary cases. */
@SpringBootTest
@AutoConfigureMockMvc
class ValidateApiMessageTest extends ApiTestBase {

    private static final String V = "/cashflow/validate";

    private ResultActions unprocessable(String body) throws Exception {
        return post(V, body).andExpect(status().isUnprocessableEntity());
    }

    @Test @DisplayName("TC-CF-067 error item has code, args and English message")
    void tc067() throws Exception {
        unprocessable(val(null, null, null, det(null, null, m("2012-12-01", 10, null))))
                .andExpect(jsonPath("$.errors[0].code").value(E))
                .andExpect(jsonPath("$.errors[0].args[0]").value("December"))
                .andExpect(jsonPath("$.errors[0].args[1]").value("2012"))
                .andExpect(jsonPath("$.errors[0].message").value("Please specify expense for December 2012."));
        unprocessable(val(true, null, null, det(0, 0)))
                .andExpect(jsonPath("$.errors[0].message").value("Total Capital needs to be a value greater than zero."));
    }

    @Test @DisplayName("TC-CF-068 every message text matches the legacy wording")
    void tc068() throws Exception {
        List<String> all = new ArrayList<>();
        // cumulative errors: the TC-CF-031 unordered example
        all.addAll(messages(unprocessable(val(null, null, null, det(null, null,
                m("2012-07-01", 1, 108), m("2012-05-01", 12, 13), m("2012-06-01", 120, 12))))));
        // expense, revenue, notes and missing capital and liability
        all.addAll(messages(unprocessable(val(true, null, null, det(null, null,
                mn("2012-05-01", null, null, "y".repeat(301)))))));
        // capital not positive, liability negative
        all.addAll(messages(unprocessable(val(true, null, null, det(-5, -1)))));
        // indebtedness ratio
        all.addAll(messages(unprocessable(val(true, 1000, 1000, det(100, 5)))));
        assertEquals(List.of(
                "Cumulative cash flow for July 2012 should be greater than zero.",
                "Cumulative cash flow for May 2012 should be greater than zero.",
                "Please specify expense for May 2012.",
                "Please specify revenue for May 2012.",
                "Notes should be less than 300 characters for May 2012.",
                "Please specify the total capital.",
                "Please specify the total liability.",
                "Total Capital needs to be a value greater than zero.",
                "Total Liability needs to be non negative.",
                "Indebtedness rate of the client is 1,005 % which is greater than allowed value of 1,000 %."),
                all);
    }

    @Test @DisplayName("TC-CF-069 indebtedness message formats numbers in English")
    void tc069() throws Exception {
        unprocessable(val(true, 1000, 1000, det(100, 5)))
                .andExpect(jsonPath("$.errors[0].message")
                        .value("Indebtedness rate of the client is 1,005 % which is greater than allowed value of 1,000 %."));
    }

    @Test @DisplayName("TC-CF-070 validate with a null month element is 400")
    void tc070() throws Exception {
        post(V, val(null, null, null, det(null, null, m("2012-05-01", 1, 1), "null"))).andExpect(status().isBadRequest());
    }

    @Test @DisplayName("TC-CF-071 validate with a null monthDate is 400")
    void tc071() throws Exception {
        post(V, val(null, null, null, det(null, null, "{'revenue':1,'expense':1}"))).andExpect(status().isBadRequest());
    }

    @Test @DisplayName("TC-CF-072 validate with null monthlyCashFlows is 400")
    void tc072() throws Exception {
        post(V, val(true, null, null, "{'totalCapital':1,'totalLiability':1}")).andExpect(status().isBadRequest());
    }

    @Test @DisplayName("TC-CF-073 null revenue and expense are business errors, not 400")
    void tc073() throws Exception {
        ResultActions r = unprocessable(val(null, null, null, det(null, null, m("2012-05-01", null, null))));
        assertEquals(List.of(E, R), codes(r));
        assertEquals(List.of("May", "May"), firstArgs(r));
        assertEquals(List.of("2012", "2012"), secondArgs(r));
    }

    @Test @DisplayName("TC-CF-088 missing or null capture flag is treated as false")
    void tc088() throws Exception {
        post(V, "{'cashFlowDetail':" + det(null, null) + "}").andExpect(status().isOk())
                .andExpect(jsonPath("$.errors").doesNotExist());
        post(V, "{'captureCapitalLiabilityInfo':null,'cashFlowDetail':" + det(null, null) + "}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.errors").doesNotExist());
    }

    @Test @DisplayName("TC-CF-089 cumulative exactly zero is an error")
    void tc089() throws Exception {
        ResultActions r = unprocessable(val(null, null, null, det(null, null, m("2012-05-01", 10, 10))));
        assertEquals(List.of(CUM), codes(r));
        assertEquals(List.of("May"), firstArgs(r));
        assertEquals(List.of("2012"), secondArgs(r));
    }

    @Test @DisplayName("TC-CF-096 400 error body for null monthDate and unreadable body")
    void tc096() throws Exception {
        post("/cashflows", "{'cashFlowDetail':" + det(1, 1, m("2012-05-01", 1, 1), "{'revenue':1,'expense':1}") + "}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].code").value("cashFlow.http.400"))
                .andExpect(jsonPath("$.errors[0].args[0]").value("cashFlowDetail.monthlyCashFlows[1].monthDate"));
        post("/cashflows", "{")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].code").value("cashFlow.http.400"))
                .andExpect(jsonPath("$.errors[0].args[0]").value("request"));
    }
}
