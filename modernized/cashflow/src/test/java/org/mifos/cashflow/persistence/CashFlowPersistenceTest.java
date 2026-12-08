package org.mifos.cashflow.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.util.List;
import java.util.Set;
import java.util.TimeZone;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CashFlowPersistenceTest {
    @Autowired
    private MockMvc mvc;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private CashFlowRepository repository;

    private TimeZone originalZone;

    @BeforeEach
    void cleanDatabase() {
        originalZone = TimeZone.getDefault();
        jdbc.update("delete from monthly_cash_flow_details");
        jdbc.update("delete from cash_flow");
    }

    @AfterEach
    void restoreTimeZone() {
        TimeZone.setDefault(originalZone);
    }

    private long save(String capital, String liability, String months) throws Exception {
        String content = mvc.perform(MockMvcRequestBuilders.post("/api/cashflow")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"totalCapital\":" + capital + ",\"totalLiability\":" + liability
                                + ",\"monthlyCashFlows\":" + months + "}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(content, "$.id")).longValue();
    }

    private int count(String sql, Object... args) {
        return jdbc.queryForObject(sql, Integer.class, args);
    }

    private static String mo(String ym, String rev, String exp) {
        return "{\"month\":\"" + ym + "-01\",\"revenue\":" + rev + ",\"expense\":" + exp + "}";
    }

    @Test @Tag("FR4") @Tag("BR-CF-003")
    @DisplayName("TC-CF-047 save cash flow")
    void tc047() throws Exception {
        long id = save("123", "123", "[" + mo("2012-01", "100.21", "50.37") + "," + mo("2012-02", "120.22", "60.59")
                + "]");
        assertEquals(1, count("select count(*) from cash_flow"));
        assertEquals(id, jdbc.queryForObject("select id from cash_flow", Long.class));
        assertEquals(2, count("select count(*) from monthly_cash_flow_details"));
    }

    @Test @Tag("FR4") @Tag("BR-CF-003") @Tag("BR-CF-025")
    @DisplayName("TC-CF-048 save cash flow with total capital and total liability")
    void tc048() throws Exception {
        long id = save("123", "456", "[" + mo("2012-01", "100.21", "50.37") + "," + mo("2012-02", "120.22", "60.59")
                + "]");
        CashFlowEntity stored = repository.findById(id).orElseThrow();
        assertEquals(123.0, stored.getCapital().doubleValue());
        assertEquals(456.0, stored.getLiability().doubleValue());
        assertEquals(2, count("select count(*) from monthly_cash_flow_details where cash_flow_id = ?", id));
    }

    @Test @Tag("FR4.1") @Tag("BR-CF-025")
    @DisplayName("TC-CF-049 legacy tables and columns are reused")
    void tc049() throws Exception {
        long id = save("123", "456", "[" + mo("2012-01", "1", "1") + "," + mo("2012-02", "2", "1") + ","
                + mo("2012-03", "3", "1") + "]");
        assertEquals(3, count("select count(*) from monthly_cash_flow_details"));
        assertEquals(3, count("select count(*) from monthly_cash_flow_details where cash_flow_id = ?", id));
        assertEquals(Set.of("id", "month_year", "revenue", "expenses", "notes", "cash_flow_id"),
                Set.copyOf(columns("MONTHLY_CASH_FLOW_DETAILS")));
        assertEquals(Set.of("id", "capital", "liability"), Set.copyOf(columns("CASH_FLOW")));
        assertEquals("NO", jdbc.queryForObject("select is_nullable from information_schema.columns where "
                + "table_name = 'MONTHLY_CASH_FLOW_DETAILS' and column_name = 'CASH_FLOW_ID'", String.class));
    }

    private List<String> columns(String table) {
        return jdbc.queryForList("select lower(column_name) from information_schema.columns where table_name = ?",
                String.class, table);
    }

    @Test @Tag("FR4") @Tag("BR-CF-003")
    @DisplayName("TC-CF-050 save with no monthly cash flows")
    void tc050() throws Exception {
        save("123", "456", "[]");
        assertEquals(1, count("select count(*) from cash_flow"));
        assertNull(jdbc.queryForObject("select capital from cash_flow", java.math.BigDecimal.class));
        assertNull(jdbc.queryForObject("select liability from cash_flow", java.math.BigDecimal.class));
        assertEquals(0, count("select count(*) from monthly_cash_flow_details"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"UTC", "Asia/Taipei"})
    @Tag("FR4") @Tag("BR-CF-003")
    @DisplayName("TC-CF-051 month is stored as a plain date regardless of JVM time zone")
    void tc051(String zone) throws Exception {
        TimeZone.setDefault(TimeZone.getTimeZone(zone));
        save("null", "null", "[{\"month\":\"2012-01-01\",\"revenue\":null,\"expense\":null,\"notes\":null}]");
        assertEquals("2012-01-01", jdbc.queryForObject("select cast(month_year as varchar) from "
                + "monthly_cash_flow_details", String.class));
        assertEquals(1, count("select count(*) from monthly_cash_flow_details where revenue is null "
                + "and expenses is null and notes is null"));
        assertNotNull(jdbc.queryForObject("select id from cash_flow", Long.class));
    }
}
