package org.mifos.cashflow.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.jayway.jsonpath.JsonPath;
import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import java.util.TimeZone;
import java.util.stream.Collectors;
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
    void clean() {
        originalZone = TimeZone.getDefault();
        jdbc.execute("delete from monthly_cash_flow_details");
        jdbc.execute("delete from cash_flow");
    }

    @AfterEach
    void restoreZone() {
        TimeZone.setDefault(originalZone);
    }

    private static String month(String ym, String rev, String exp) {
        return "{\"month\":\"" + ym + "-01\",\"revenue\":" + rev + ",\"expense\":" + exp + "}";
    }

    private Long save(String capital, String liability, String months) throws Exception {
        String body = "{\"totalCapital\":" + capital + ",\"totalLiability\":" + liability
                + ",\"monthlyCashFlows\":" + months + "}";
        String res = mvc.perform(post("/api/cashflow").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk())
                .andReturn().getResponse().getContentAsString();
        Number id = JsonPath.read(res, "$.id");
        return id == null ? null : id.longValue();
    }

    private int count(String table) {
        return jdbc.queryForObject("select count(*) from " + table, Integer.class);
    }

    @Test
    @DisplayName("TC-CF-047 存檔回傳 id＝cash_flow 唯一一筆的 id；明細 2 筆")
    @Tag("FR4") @Tag("BR-CF-003")
    void tc047() throws Exception {
        Long id = save("123", "123", "[" + month("2012-01", "100.21", "50.37") + "," + month("2012-02", "120.22", "60.59") + "]");
        assertNotNull(id);
        assertEquals(1, count("cash_flow"));
        assertEquals(id, jdbc.queryForObject("select id from cash_flow", Long.class));
        assertEquals(2, count("monthly_cash_flow_details"));
    }

    @Test
    @DisplayName("TC-CF-048 存後讀回 capital 123.0、liability 456.0、2 筆明細")
    @Tag("FR4") @Tag("BR-CF-003") @Tag("BR-CF-025")
    void tc048() throws Exception {
        Long id = save("123", "456", "[" + month("2012-01", "100.21", "50.37") + "," + month("2012-02", "120.22", "60.59") + "]");
        CashFlowEntity saved = repository.findById(id).orElseThrow();
        assertEquals(123.0, saved.getCapital().doubleValue());
        assertEquals(456.0, saved.getLiability().doubleValue());
        assertEquals(2, jdbc.queryForObject("select count(*) from monthly_cash_flow_details where cash_flow_id = ?",
                Integer.class, id));
    }

    @Test
    @DisplayName("TC-CF-049 3 筆明細的 cash_flow_id＝回傳 id；欄位名稱沿用舊表")
    @Tag("FR4.1") @Tag("BR-CF-025")
    void tc049() throws Exception {
        Long id = save("123", "456", "[" + month("2012-01", "1", "1") + "," + month("2012-02", "2", "1") + ","
                + month("2012-03", "3", "1") + "]");
        assertEquals(3, count("monthly_cash_flow_details"));
        assertEquals(3, jdbc.queryForObject("select count(*) from monthly_cash_flow_details where cash_flow_id = ?",
                Integer.class, id));
        assertEquals(Set.of("id", "month_year", "revenue", "expenses", "notes", "cash_flow_id"), columns("monthly_cash_flow_details"));
        assertEquals(Set.of("id", "capital", "liability"), columns("cash_flow"));
    }

    private Set<String> columns(String table) {
        List<String> names = jdbc.queryForList(
                "select lower(column_name) from information_schema.columns where lower(table_name) = ?", String.class, table);
        return names.stream().collect(Collectors.toSet());
    }

    @Test
    @DisplayName("TC-CF-050 空清單：cash_flow 1 筆，capital、liability 為 null，明細 0 筆")
    @Tag("FR4") @Tag("BR-CF-003")
    void tc050() throws Exception {
        save("123", "456", "[]");
        assertEquals(1, count("cash_flow"));
        assertNull(jdbc.queryForObject("select capital from cash_flow", BigDecimal.class));
        assertNull(jdbc.queryForObject("select liability from cash_flow", BigDecimal.class));
        assertEquals(0, count("monthly_cash_flow_details"));
    }

    @ParameterizedTest(name = "時區 {0}")
    @ValueSource(strings = {"UTC", "Asia/Taipei"})
    @DisplayName("TC-CF-051 month_year＝2012-01-01，不受 JVM 時區影響；其餘欄位為 NULL")
    @Tag("FR4") @Tag("BR-CF-003")
    void tc051(String zone) throws Exception {
        TimeZone.setDefault(TimeZone.getTimeZone(zone));
        save("null", "null", "[{\"month\":\"2012-01-01\",\"revenue\":null,\"expense\":null,\"notes\":null}]");
        assertEquals("2012-01-01", jdbc.queryForObject(
                "select cast(month_year as varchar) from monthly_cash_flow_details", String.class));
        assertNull(jdbc.queryForObject("select revenue from monthly_cash_flow_details", BigDecimal.class));
        assertNull(jdbc.queryForObject("select expenses from monthly_cash_flow_details", BigDecimal.class));
        assertNull(jdbc.queryForObject("select notes from monthly_cash_flow_details", String.class));
    }
}
