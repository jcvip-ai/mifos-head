package org.mifos.cashflow.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mifos.cashflow.domain.CashFlow;
import org.mifos.cashflow.domain.MonthlyCashFlow;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.jdbc.core.JdbcTemplate;

@DataJpaTest
class CashFlowMappingTest {

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private CashFlowRepository repository;

    @Autowired
    private TestEntityManager em;

    private Map<String, Map<String, Object>> columns(String table) {
        Map<String, Map<String, Object>> result = new java.util.HashMap<>();
        for (Map<String, Object> row : jdbc.queryForList(
                "SELECT COLUMN_NAME, DATA_TYPE, IS_NULLABLE FROM INFORMATION_SCHEMA.COLUMNS WHERE UPPER(TABLE_NAME) = ?",
                table.toUpperCase())) {
            result.put(((String) row.get("COLUMN_NAME")).toLowerCase(), row);
        }
        return result;
    }

    @Test
    @DisplayName("TC-CF-036 cash_flow 與 monthly_cash_flow_details 的欄位結構；子表新增 2 列且 cash_flow_id = 該 id；交易結束後仍可取得 2 筆月份")
    void tableAndColumnStructure() {
        assertThat(columns("cash_flow").keySet()).containsExactlyInAnyOrder("id", "capital", "liability");
        Map<String, Map<String, Object>> child = columns("monthly_cash_flow_details");
        assertThat(child.keySet()).containsExactlyInAnyOrder("id", "month_year", "revenue", "expenses", "notes", "cash_flow_id");
        assertThat(child.get("month_year").get("DATA_TYPE")).isEqualTo("DATE");
        assertThat(child.get("cash_flow_id").get("IS_NULLABLE")).isEqualTo("NO");

        Integer before = jdbc.queryForObject("SELECT COUNT(*) FROM monthly_cash_flow_details", Integer.class);
        CashFlow cashFlow = new CashFlow();
        cashFlow.add(new MonthlyCashFlow(LocalDate.of(2012, 5, 1), new BigDecimal("1"), new BigDecimal("2"), "a"));
        cashFlow.add(new MonthlyCashFlow(LocalDate.of(2012, 6, 1), new BigDecimal("3"), new BigDecimal("4"), "b"));
        Long id = repository.save(cashFlow).getId();
        em.flush();
        em.clear();

        Integer after = jdbc.queryForObject("SELECT COUNT(*) FROM monthly_cash_flow_details", Integer.class);
        assertThat(after - before).isEqualTo(2);
        Integer linked = jdbc.queryForObject(
                "SELECT COUNT(*) FROM monthly_cash_flow_details WHERE cash_flow_id = ?", Integer.class, id);
        assertThat(linked).isEqualTo(2);
        List<MonthlyCashFlow> months = repository.findById(id).orElseThrow().getMonthlyCashFlows();
        assertThat(months).hasSize(2);
    }
}
