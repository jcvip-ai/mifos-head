package org.mifos.cashflow.config;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = "cashflow.max-months=5")
class CashFlowPropertiesTest {

    @Autowired
    private MockMvc mvc;

    private org.springframework.test.web.servlet.ResultActions months(int n) throws Exception {
        return mvc.perform(MockMvcRequestBuilders.post("/cashflow/months").contentType(MediaType.APPLICATION_JSON)
                .content("{\"startYear\":2012,\"startMonth\":1,\"numberOfMonths\":" + n + "}"));
    }

    @Test @DisplayName("TC-CF-097 max-months can be configured")
    void tc097() throws Exception {
        months(5).andExpect(status().isOk());
        months(6).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.errors[0].args[0]").value(5))
                .andExpect(jsonPath("$.errors[0].message").value("Number of months should not be greater than 5."));
    }
}
