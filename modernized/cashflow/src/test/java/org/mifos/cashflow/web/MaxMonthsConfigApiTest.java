package org.mifos.cashflow.web;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;

@SpringBootTest(properties = "cashflow.max-months=12")
@AutoConfigureMockMvc
class MaxMonthsConfigApiTest extends ApiTestSupport {

    @ParameterizedTest(name = "n={0} -> {1}")
    @CsvSource({"12,200", "13,400", "12.5,400"})
    @DisplayName("TC-CF-012 cashflow.max-months is configurable (12)")
    void maxMonthsConfigurable(String n, int status) throws Exception {
        var r = post("/api/cashflow/months", obj("startYear", "2012", "startMonth", "1", "numberOfMonths", n));
        if (status == 200) {
            r.andExpect(status().isOk()).andExpect(jsonPath("$.monthlyCashFlows.length()").value(12));
        } else {
            expect400(r);
        }
    }
}
