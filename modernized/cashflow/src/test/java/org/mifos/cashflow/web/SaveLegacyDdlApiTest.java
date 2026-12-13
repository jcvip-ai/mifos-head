package org.mifos.cashflow.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mifos.cashflow.web.TestJson.arr;
import static org.mifos.cashflow.web.TestJson.m;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.sql.Date;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mifos.cashflow.domain.CashFlow;
import org.mifos.cashflow.persistence.CashFlowRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("legacy-ddl")
class SaveLegacyDdlApiTest {
    @Autowired
    MockMvc mvc;
    @Autowired
    CashFlowRepository repository;
    @Autowired
    JdbcTemplate jdbc;

    @BeforeEach
    void clean() {
        repository.deleteAll();
    }

    @Test
    @DisplayName("TC-CF-068 手寫 schema.sql（ddl-auto=none）與實體相容")
    void saveOnHandWrittenDdl() throws Exception {
        MvcResult res = mvc.perform(MockMvcRequestBuilders.post("/api/cashflow/save").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"totalCapital\":123,\"totalLiability\":456,\"monthlyCashFlows\":" + arr(m("2012-05", "100", "10")) + "}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").isNumber()).andReturn();
        int id = JsonPath.<Integer>read(res.getResponse().getContentAsString(), "$.id");
        CashFlow saved = repository.findById(id).orElseThrow();
        assertThat(saved.getCapital().doubleValue()).isEqualTo(123.0);
        assertThat(saved.getLiability().doubleValue()).isEqualTo(456.0);
        List<Map<String, Object>> rows = jdbc.queryForList("select * from monthly_cash_flow_details");
        assertThat(rows).hasSize(1);
        assertThat(((Date) rows.get(0).get("month_year")).toLocalDate()).isEqualTo(LocalDate.of(2012, 5, 1));
    }
}
