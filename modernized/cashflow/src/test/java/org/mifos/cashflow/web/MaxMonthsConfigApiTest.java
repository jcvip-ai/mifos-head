package org.mifos.cashflow.web;

import static org.mifos.cashflow.web.TestJson.expect400;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

@SpringBootTest(properties = "cashflow.max-months=12")
@AutoConfigureMockMvc
class MaxMonthsConfigApiTest {
    @Autowired
    MockMvc mvc;

    @ParameterizedTest(name = "n={0} → {1}")
    @CsvSource({"12,200", "13,400", "12.5,400"})
    @DisplayName("TC-CF-012 cashflow.max-months=12：12 筆通過，13 與 12.5 回 400")
    void maxMonthsConfigurable(String n, int status) throws Exception {
        ResultActions r = mvc.perform(MockMvcRequestBuilders.post("/api/cashflow/months")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"startYear\":2012,\"startMonth\":1,\"numberOfMonths\":" + n + "}"));
        if (status == 200) {
            r.andExpect(status().isOk()).andExpect(jsonPath("$.monthlyCashFlows.length()").value(12));
        } else {
            expect400(r);
        }
    }
}
