package org.mifos.cashflow.api;

import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mifos.cashflow.service.CashFlowCalculationService;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

@SpringBootTest
@AutoConfigureMockMvc
class ApiErrorHandlingWebTest extends ApiTestBase {

    @MockitoBean
    private CashFlowCalculationService calculation;

    @Test @DisplayName("TC-CF-093 unexpected exception becomes 500 in the common error format")
    void tc093() throws Exception {
        when(calculation.monthsFor(anyInt(), anyInt(), anyDouble())).thenThrow(new IllegalStateException("boom"));
        post("/cashflow/months", "{'startYear':2012,'startMonth':1,'numberOfMonths':3}")
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.errors[0].code").value("cashFlow.http.500"))
                .andExpect(jsonPath("$.errors[0].args").isEmpty())
                .andExpect(jsonPath("$.errors[0].message").value("Internal server error."));
    }

    @Test @DisplayName("TC-CF-094 405, 415 and 404 keep their status with the common error format")
    void tc094() throws Exception {
        get("/cashflow/validate").andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.errors[0].code").value("cashFlow.http.405"));
        mvc.perform(MockMvcRequestBuilders.post("/cashflow/validate").contentType(MediaType.TEXT_PLAIN).content("x"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.errors[0].code").value("cashFlow.http.415"));
        get("/cashflow/nothing").andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errors[0].code").value("cashFlow.http.404"));
    }
}
