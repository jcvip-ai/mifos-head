package org.mifos.cashflow.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mifos.cashflow.domain.CashFlow;
import org.mifos.cashflow.domain.MonthlyCashFlow;
import org.mifos.cashflow.persistence.CashFlowRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
class SaveApiTest extends ApiTestSupport {

    @Autowired
    private CashFlowRepository repository;
    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void clean() {
        repository.deleteAll();
    }

    private ResultActions save(String cap, String liab, String months) throws Exception {
        return post("/api/cashflow/save", obj("totalCapital", cap, "totalLiability", liab, "monthlyCashFlows", months));
    }

    private CashFlow load(ResultActions r) throws Exception {
        return repository.findById(Integer.valueOf(read(r, "$.id"))).orElseThrow();
    }

    private static List<MonthlyCashFlow> sorted(CashFlow cf) {
        return cf.getMonthlyCashFlowDetails().stream()
                .sorted(Comparator.comparing(MonthlyCashFlow::getMonthYear)).toList();
    }

    @Test
    @DisplayName("TC-CF-049 save basic cash flow")
    void saveBasic() throws Exception {
        ResultActions r = save("123", "456", arr(m("2012-05", "100", "40", "n"))).andExpect(status().isOk());
        int id = Integer.parseInt(read(r, "$.id"));
        List<Map<String, Object>> parents = jdbc.queryForList("select id from cash_flow");
        assertThat(parents).hasSize(1);
        assertThat(((Number) parents.get(0).get("ID")).intValue()).isEqualTo(id);
        List<Map<String, Object>> rows = jdbc.queryForList(
                "select month_year, revenue, expenses, notes from monthly_cash_flow_details");
        assertThat(rows).hasSize(1);
        assertThat(String.valueOf(rows.get(0).get("MONTH_YEAR"))).isEqualTo("2012-05-01");
        assertThat((BigDecimal) rows.get(0).get("REVENUE")).isEqualByComparingTo("100");
        assertThat((BigDecimal) rows.get(0).get("EXPENSES")).isEqualByComparingTo("40");
        assertThat(rows.get(0).get("NOTES")).isEqualTo("n");
    }

    @Test
    @DisplayName("TC-CF-050 save writes total capital and liability")
    void saveTotals() throws Exception {
        CashFlow cf = load(save("123", "456", arr(m("2012-05", "100", "10"))).andExpect(status().isOk()));
        assertThat(cf.getCapital().doubleValue()).isEqualTo(123.0);
        assertThat(cf.getLiability().doubleValue()).isEqualTo(456.0);
    }

    static Stream<String> noMonths() {
        return Stream.of(ABSENT, null, "[]");
    }

    @ParameterizedTest(name = "months={0}")
    @MethodSource("noMonths")
    @DisplayName("TC-CF-051 no months -> totals not stored")
    void saveNoMonths(String months) throws Exception {
        CashFlow cf = load(save("123", "456", months).andExpect(status().isOk()));
        assertThat(cf.getCapital()).isNull();
        assertThat(cf.getLiability()).isNull();
        assertThat(jdbc.queryForObject("select count(*) from monthly_cash_flow_details", Integer.class)).isZero();
    }

    @Test
    @DisplayName("TC-CF-052 save does not validate")
    void saveNoValidation() throws Exception {
        CashFlow cf = load(save(null, null, arr(m("2012-05", null, null, null), m("2012-06", "5", "50")))
                .andExpect(status().isOk()));
        List<MonthlyCashFlow> rows = sorted(cf);
        assertThat(rows).hasSize(2);
        assertThat(rows.get(0).getRevenue()).isNull();
        assertThat(rows.get(0).getExpense()).isNull();
        assertThat(rows.get(0).getNotes()).isNull();
        assertThat(rows.get(1).getRevenue()).isEqualByComparingTo("5");
        assertThat(rows.get(1).getExpense()).isEqualByComparingTo("50");
        assertThat(rows.get(1).getNotes()).isNull();
    }

    @Test
    @DisplayName("TC-CF-053 bad month element -> 400 and nothing stored")
    void saveBadElement() throws Exception {
        expect400(save("123", "456", "[null]"));
        expect400(save("123", "456", arr("{\"revenue\":1,\"expense\":1}")));
        assertThat(repository.count()).isZero();
        assertThat(jdbc.queryForObject("select count(*) from monthly_cash_flow_details", Integer.class)).isZero();
    }

    private Set<String> columns(String table, String nameFilter) {
        return new TreeSet<>(jdbc.queryForList("select column_name from information_schema.columns "
                + "where table_name = ? and table_schema = 'PUBLIC'", String.class, table));
    }

    @Test
    @DisplayName("TC-CF-054 table structure of the entity mapping")
    void tableStructure() throws Exception {
        ResultActions r = save("123", "456", arr(m("2012-05", "100", "40", "n"), m("2012-06", "5", "1")))
                .andExpect(status().isOk());
        int id = Integer.parseInt(read(r, "$.id"));
        assertThat(columns("CASH_FLOW", null)).containsExactlyInAnyOrder("ID", "CAPITAL", "LIABILITY");
        assertThat(columns("MONTHLY_CASH_FLOW_DETAILS", null)).containsExactlyInAnyOrder(
                "ID", "MONTH_YEAR", "REVENUE", "EXPENSES", "NOTES", "CASH_FLOW_ID");
        Map<String, Object> col = jdbc.queryForMap("select is_nullable, data_type from information_schema.columns "
                + "where table_name = 'MONTHLY_CASH_FLOW_DETAILS' and column_name = 'CASH_FLOW_ID'");
        assertThat(col.get("IS_NULLABLE")).isEqualTo("NO");
        assertThat(jdbc.queryForObject("select data_type from information_schema.columns where table_name = "
                + "'MONTHLY_CASH_FLOW_DETAILS' and column_name = 'MONTH_YEAR'", String.class)).isEqualTo("DATE");
        List<Map<String, Object>> rows = jdbc.queryForList(
                "select month_year, cash_flow_id from monthly_cash_flow_details order by month_year");
        assertThat(rows).hasSize(2);
        assertThat(rows).allSatisfy(row -> assertThat(((Number) row.get("CASH_FLOW_ID")).intValue()).isEqualTo(id));
        assertThat(String.valueOf(rows.get(0).get("MONTH_YEAR"))).isEqualTo("2012-05-01");
        assertThat(LocalDate.parse(String.valueOf(rows.get(1).get("MONTH_YEAR")))).isEqualTo(LocalDate.of(2012, 6, 1));
    }
}
