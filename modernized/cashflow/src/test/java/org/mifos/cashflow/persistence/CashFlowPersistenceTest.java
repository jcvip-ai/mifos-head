package org.mifos.cashflow.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.ResultSet;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TimeZone;

import javax.sql.DataSource;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mifos.cashflow.domain.CashFlow;
import org.mifos.cashflow.model.CashFlowDetail;
import org.mifos.cashflow.model.MonthlyCashFlowDetail;
import org.mifos.cashflow.service.CashFlowService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@DataJpaTest
@Import(CashFlowService.class)
class CashFlowPersistenceTest {

    private static final LocalDateTime DEC = LocalDateTime.parse("2012-12-01T01:01:01.001");

    @Autowired
    private CashFlowService service;
    @Autowired
    private CashFlowRepository repository;
    @Autowired
    private TestEntityManager em;
    @Autowired
    private DataSource dataSource;

    private static MonthlyCashFlowDetail month(LocalDateTime dt, String rev, String exp, String notes) {
        return new MonthlyCashFlowDetail(dt, rev == null ? null : new BigDecimal(rev),
                exp == null ? null : new BigDecimal(exp), notes);
    }

    private CashFlow reload(Integer id) {
        em.flush();
        em.clear();
        return repository.findById(id).orElseThrow();
    }

    @Test
    @DisplayName("TC-CF-045 儲存後讀回資本與負債")
    void saveCapLiab() {
        Integer id = service.save(new CashFlowDetail(new BigDecimal("123"), new BigDecimal("456"),
                List.of(month(DEC, null, null, null))));
        CashFlow cf = reload(id);
        assertThat(cf.getCapital().doubleValue()).isEqualTo(123.0);
        assertThat(cf.getLiability().doubleValue()).isEqualTo(456.0);
    }

    @Test
    @DisplayName("TC-CF-046 空月份清單時資本與負債為 null")
    void saveEmpty() {
        Integer id = service.save(new CashFlowDetail(new BigDecimal("123"), new BigDecimal("456"), List.of()));
        assertThat(id).isNotNull();
        CashFlow cf = reload(id);
        assertThat(cf.getCapital()).isNull();
        assertThat(cf.getLiability()).isNull();
    }

    @Test
    @DisplayName("TC-CF-047 month_year 不受 JVM 時區影響")
    void tzMonthYear() {
        TimeZone original = TimeZone.getDefault();
        try {
            for (String zone : List.of("UTC", "Pacific/Kiritimati", "America/Los_Angeles")) {
                TimeZone.setDefault(TimeZone.getTimeZone(zone));
                Integer id = service.save(new CashFlowDetail(null, null, List.of(month(DEC, "1", "1", null))));
                CashFlow cf = reload(id);
                assertThat(cf.getMonthlyCashFlows().get(0).getMonthYear()).isEqualTo(LocalDate.of(2012, 12, 1));
            }
        } finally {
            TimeZone.setDefault(original);
        }
    }

    @Test
    @DisplayName("TC-CF-048 儲存不驗證，原值複製")
    void saveNoValid() {
        Integer id = service.save(new CashFlowDetail(new BigDecimal("-5"), null,
                List.of(month(DEC, null, "12.50", "備註A"))));
        assertThat(id).isNotNull();
        CashFlow cf = reload(id);
        var saved = cf.getMonthlyCashFlows().get(0);
        assertThat(saved.getRevenue()).isNull();
        assertThat(saved.getExpenses()).isEqualByComparingTo("12.50");
        assertThat(saved.getNotes()).isEqualTo("備註A");
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    @DisplayName("TC-CF-049 資料表與欄位結構")
    void schema() throws Exception {
        Integer id = service.save(new CashFlowDetail(new BigDecimal("1"), new BigDecimal("2"), List.of(
                month(DEC, "1", "1", null), month(DEC.plusMonths(1), "1", "1", null),
                month(DEC.plusMonths(2), "1", "1", null))));

        Map<String, String> cashFlow = columns("CASH_FLOW");
        assertThat(cashFlow.keySet()).contains("ID", "CAPITAL", "LIABILITY");
        Map<String, String> details = columns("MONTHLY_CASH_FLOW_DETAILS");
        assertThat(details.keySet()).contains("ID", "MONTH_YEAR", "REVENUE", "EXPENSES", "NOTES", "CASH_FLOW_ID");
        assertThat(details.get("CASH_FLOW_ID")).isEqualTo("NO");
        assertThat(repository.findById(id).orElseThrow().getMonthlyCashFlows()).hasSize(3);
    }

    private Map<String, String> columns(String table) throws Exception {
        Map<String, String> result = new HashMap<>();
        try (Connection c = dataSource.getConnection();
                ResultSet rs = c.getMetaData().getColumns(null, null, table, null)) {
            while (rs.next()) {
                result.put(rs.getString("COLUMN_NAME").toUpperCase(), rs.getString("IS_NULLABLE"));
            }
        }
        return result;
    }
}
