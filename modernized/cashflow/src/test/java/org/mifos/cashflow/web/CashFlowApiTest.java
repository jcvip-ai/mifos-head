package org.mifos.cashflow.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class CashFlowApiTest {

    @Autowired
    private MockMvc mvc;

    private String validate(String body) throws Exception {
        return mvc.perform(post("/api/v1/cashflow/validation").contentType(MediaType.APPLICATION_JSON)
                .content(body)).andExpect(status().is(422)).andReturn().getResponse()
                .getContentAsString();
    }

    @Test
    @DisplayName("TC-CF-050 兩次送出皆為 422，內容相同")
    void returns422() throws Exception {
        String body = """
                {"captureCapitalLiabilityInfo":true,
                 "cashFlowDetail":{"totalCapital":0,"totalLiability":5,"monthlyCashFlows":[]}}
                """;
        String first = validate(body);
        String second = validate(body);
        assertThat(second).isEqualTo(first);
        mvc.perform(post("/api/v1/cashflow/validation").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].code").value("cashFlowForm.totalCapital.should.be.greater.than.zero"))
                .andExpect(jsonPath("$[0].args.length()").value(0))
                .andExpect(jsonPath("$[0].message").isNotEmpty());
    }

    @Test
    @DisplayName("TC-CF-055 負債比訊息文字")
    void ratioMessage() throws Exception {
        String body = """
                {"captureCapitalLiabilityInfo":true,"loanAmount":1000,"indebtednessRatio":1000,
                 "cashFlowDetail":{"totalCapital":100,"totalLiability":5,"monthlyCashFlows":[]}}
                """;
        String response = validate(body);
        assertThat(response).contains(" % which is greater than allowed value of ");
        assertThat(response).doesNotContain("lesser than the allowable value");
    }
}
