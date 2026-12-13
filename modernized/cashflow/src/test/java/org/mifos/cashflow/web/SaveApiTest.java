package org.mifos.cashflow.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mifos.cashflow.web.TestJson.arr;
import static org.mifos.cashflow.web.TestJson.expect400;
import static org.mifos.cashflow.web.TestJson.m;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.math.BigDecimal;
import java.sql.Date;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mifos.cashflow.domain.CashFlow;
import org.mifos.cashflow.persistence.CashFlowRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

@SpringBootTest
@AutoConfigureMockMvc
class SaveApiTest {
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

    private ResultActions save(String json) throws Exception {
        return mvc.perform(MockMvcRequestBuilders.post("/api/cashflow/save")
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private static String e6(String cap, String liab, String months) {
        return "{\"totalCapital\":" + cap + ",\"totalLiability\":" + liab
                + (months == null ? "" : ",\"monthlyCashFlows\":" + months) + "}";
    }

    private int idOf(ResultActions r) throws Exception {
        MvcResult res = r.andExpect(status().isOk()).andExpect(jsonPath("$.id").isNumber()).andReturn();
        return JsonPath.<Integer>read(res.getResponse().getContentAsString(), "$.id");
    }

    private int count(String table) {
        return jdbc.queryForObject("select count(*) from " + table, Integer.class);
    }

    private List<Map<String, Object>> children() {
        return jdbc.queryForList("select * from monthly_cash_flow_details order by month_year");
    }

    @Test
    @DisplayName("TC-CF-049 儲存基本案例：一列父、一列子")
    void saveBasic() throws Exception {
        int id = idOf(save(e6("123", "456", arr(m("2012-05", "100", "40", "n")))));
        assertThat(jdbc.queryForList("select id from cash_flow")).hasSize(1);
        assertThat(jdbc.queryForObject("select id from cash_flow", Integer.class)).isEqualTo(id);
        List<Map<String, Object>> rows = children();
        assertThat(rows).hasSize(1);
        Map<String, Object> row = rows.get(0);
        assertThat(((Date) row.get("month_year")).toLocalDate()).isEqualTo(LocalDate.of(2012, 5, 1));
        assertThat((BigDecimal) row.get("revenue")).isEqualByComparingTo("100");
        assertThat((BigDecimal) row.get("expenses")).isEqualByComparingTo("40");
        assertThat(row.get("notes")).isEqualTo("n");
    }

    @Test
    @DisplayName("TC-CF-050 儲存總資本與總負債")
    void saveTotals() throws Exception {
        int id = idOf(save(e6("123", "456", arr(m("2012-05", "100", "10")))));
        CashFlow saved = repository.findById(id).orElseThrow();
        assertThat(saved.getCapital().doubleValue()).isEqualTo(123.0);
        assertThat(saved.getLiability().doubleValue()).isEqualTo(456.0);
    }

    static Stream<Arguments> noMonths() {
        return Stream.of(Arguments.of("a 缺席", null), Arguments.of("b null", "null"), Arguments.of("c []", "[]"));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("noMonths")
    @DisplayName("TC-CF-051 沒有月份時總額存 null（舊缺陷保留）")
    void saveNoMonths(String label, String months) throws Exception {
        int id = idOf(save(e6("123", "456", months)));
        CashFlow saved = repository.findById(id).orElseThrow();
        assertThat(saved.getCapital()).isNull();
        assertThat(saved.getLiability()).isNull();
        assertThat(count("monthly_cash_flow_details")).isZero();
    }

    @Test
    @DisplayName("TC-CF-052 儲存不驗證：null 欄位照存")
    void saveNoValidation() throws Exception {
        idOf(save(e6("null", "null", arr(m("2012-05", "null", "null", null), m("2012-06", "5", "50")))));
        List<Map<String, Object>> rows = children();
        assertThat(rows).hasSize(2);
        assertThat(rows.get(0).get("revenue")).isNull();
        assertThat(rows.get(0).get("expenses")).isNull();
        assertThat(rows.get(0).get("notes")).isNull();
        assertThat((BigDecimal) rows.get(1).get("revenue")).isEqualByComparingTo("5");
        assertThat((BigDecimal) rows.get(1).get("expenses")).isEqualByComparingTo("50");
        assertThat(rows.get(1).get("notes")).isNull();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("badElements")
    @DisplayName("TC-CF-053 元素為 null 或缺 month → 400，資料庫無新增列")
    void saveBadElement(String label, String months) throws Exception {
        expect400(save(e6("123", "456", months)));
        assertThat(count("cash_flow")).isZero();
        assertThat(count("monthly_cash_flow_details")).isZero();
    }

    static Stream<Arguments> badElements() {
        return Stream.of(Arguments.of("a [null]", "[null]"),
                Arguments.of("b 缺 month", "[{\"revenue\":1,\"expense\":1}]"));
    }

    private List<String> columns(String table, String column) {
        return jdbc.queryForList("select " + column + " from information_schema.columns where table_schema='PUBLIC'"
                + " and upper(table_name)=upper(?)", String.class, table);
    }

    @Test
    @DisplayName("TC-CF-054 表結構：欄位名、cash_flow_id NOT NULL 等於父列 id、month_year 為 DATE")
    void tableStructure() throws Exception {
        int id = idOf(save(e6("123", "456", arr(m("2012-05", "100", "40", "n"), m("2012-06", "5", "1")))));
        assertThat(columns("cash_flow", "column_name")).extracting(String::toUpperCase)
                .containsExactlyInAnyOrder("ID", "CAPITAL", "LIABILITY");
        assertThat(columns("monthly_cash_flow_details", "column_name")).extracting(String::toUpperCase)
                .containsExactlyInAnyOrder("ID", "MONTH_YEAR", "REVENUE", "EXPENSES", "NOTES", "CASH_FLOW_ID");
        assertThat(jdbc.queryForObject("select data_type from information_schema.columns where upper(table_name)="
                + "'MONTHLY_CASH_FLOW_DETAILS' and upper(column_name)='MONTH_YEAR'", String.class)).isEqualTo("DATE");
        assertThat(jdbc.queryForObject("select is_nullable from information_schema.columns where upper(table_name)="
                + "'MONTHLY_CASH_FLOW_DETAILS' and upper(column_name)='CASH_FLOW_ID'", String.class)).isEqualTo("NO");
        List<Map<String, Object>> rows = children();
        assertThat(rows).hasSize(2);
        assertThat(rows).allSatisfy(row -> assertThat(row.get("cash_flow_id")).isEqualTo(id));
        assertThat(((Date) rows.get(0).get("month_year")).toLocalDate()).isEqualTo(LocalDate.of(2012, 5, 1));
    }
}
