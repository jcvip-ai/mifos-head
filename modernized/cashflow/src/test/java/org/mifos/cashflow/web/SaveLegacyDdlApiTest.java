package org.mifos.cashflow.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mifos.cashflow.domain.CashFlow;
import org.mifos.cashflow.persistence.CashFlowRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("legacy-ddl")
class SaveLegacyDdlApiTest extends ApiTestSupport {

    @Autowired
    private CashFlowRepository repository;

    @BeforeEach
    void clean() {
        repository.deleteAll();
    }

    @Test
    @DisplayName("TC-CF-068 save works on the hand-written schema.sql")
    void saveOnHandWrittenDdl() throws Exception {
        ResultActions r = post("/api/cashflow/save", obj("totalCapital", "123", "totalLiability", "456",
                "monthlyCashFlows", arr(m("2012-05", "100", "10")))).andExpect(status().isOk());
        CashFlow cf = repository.findById(Integer.valueOf(read(r, "$.id"))).orElseThrow();
        assertThat(cf.getCapital().doubleValue()).isEqualTo(123.0);
        assertThat(cf.getLiability().doubleValue()).isEqualTo(456.0);
        assertThat(cf.getMonthlyCashFlowDetails()).hasSize(1);
        assertThat(cf.getMonthlyCashFlowDetails().get(0).getMonthYear().toString()).isEqualTo("2012-05-01");
    }
}
