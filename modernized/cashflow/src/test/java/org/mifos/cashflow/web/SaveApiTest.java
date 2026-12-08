package org.mifos.cashflow.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.sql.Date;
import java.time.LocalDate;
import java.util.List;
import java.util.TimeZone;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mifos.cashflow.domain.CashFlow;
import org.mifos.cashflow.persistence.CashFlowRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/** OP9 儲存與 H2 資料表。 */
class SaveApiTest extends ApiTestBase {

    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private CashFlowRepository repository;

    @BeforeEach
    void clean() {
        jdbc.update("delete from monthly_cash_flow_details");
        jdbc.update("delete from cash_flow");
    }

    private static String save(String months, Object cap, Object liab) {
        return "{\"monthlyCashFlows\":" + months + ",\"totalCapital\":" + cap + ",\"totalLiability\":" + liab + "}";
    }

    private int created(String body) throws Exception {
        MvcResult r = post(BASE, body);
        assertThat(status(r)).isEqualTo(201);
        return body(r).get("id").asInt();
    }

    private int count(String table) {
        return jdbc.queryForObject("select count(*) from " + table, Integer.class);
    }

    @Test
    @DisplayName("TC-CF-044 儲存後回傳 id，資料表列數正確")
    void tc044() throws Exception {
        int id = created(save(arr(month("2012-12-01", "100.21", "50.37"), month("2013-01-01", "120.22", "60.59")), 123, 123));
        assertThat(count("cash_flow")).isEqualTo(1);
        assertThat(count("monthly_cash_flow_details")).isEqualTo(2);
        assertThat(jdbc.queryForObject("select id from cash_flow", Integer.class)).isEqualTo(id);
        assertThat(jdbc.queryForObject("select capital from cash_flow", BigDecimal.class)).isEqualByComparingTo("123");
        assertThat(jdbc.queryForObject("select liability from cash_flow", BigDecimal.class)).isEqualByComparingTo("123");
    }

    @Test
    @DisplayName("TC-CF-045 存入後讀回資本與負債")
    void tc045() throws Exception {
        int id = created(save(arr(month("2012-12-01", "100.21", "50.37"), month("2013-01-01", "120.22", "60.59")), 123, 456));
        CashFlow cf = repository.findById(id).orElseThrow();
        assertThat(cf.getCapital().doubleValue()).isEqualTo(123d);
        assertThat(cf.getLiability().doubleValue()).isEqualTo(456d);
        assertThat(cf.getMonthlyCashFlows()).hasSize(2);
    }

    @Test
    @DisplayName("TC-CF-046 月份為空清單時資本與負債為空值")
    void tc046() throws Exception {
        int id = created(save("[]", 123, 456));
        CashFlow cf = repository.findById(id).orElseThrow();
        assertThat(cf.getCapital()).isNull();
        assertThat(cf.getLiability()).isNull();
    }

    @Test
    @DisplayName("TC-CF-047 月份以日期存取，不受預設時區影響")
    void tc047() throws Exception {
        TimeZone original = TimeZone.getDefault();
        try {
            for (String zone : new String[] {"UTC", "Asia/Taipei"}) {
                TimeZone.setDefault(TimeZone.getTimeZone(zone));
                int id = created(save(arr(month("2012-12-01", 100, 40)), 123, 456));
                CashFlow cf = repository.findById(id).orElseThrow();
                assertThat(cf.getMonthlyCashFlows().get(0).getMonthYear()).isEqualTo(LocalDate.of(2012, 12, 1));
            }
        } finally {
            TimeZone.setDefault(original);
        }
    }

    @Test
    @DisplayName("TC-CF-048 資料表內容與 cash_flow_id 必填")
    void tc048() throws Exception {
        int id = created(save(arr(month("2012-12-01", 100, 40), month("2013-01-01", 50, 10)), 123, 456));
        assertThat(jdbc.queryForObject("select capital from cash_flow where id=?", BigDecimal.class, id)).isEqualByComparingTo("123");
        assertThat(jdbc.queryForObject("select liability from cash_flow where id=?", BigDecimal.class, id)).isEqualByComparingTo("456");
        assertThat(jdbc.queryForObject("select count(*) from monthly_cash_flow_details where cash_flow_id=?", Integer.class, id))
                .isEqualTo(2);
        List<Date> dates = jdbc.queryForList(
                "select month_year from monthly_cash_flow_details where cash_flow_id=? order by month_year", Date.class, id);
        assertThat(dates.get(0).toLocalDate()).isEqualTo(LocalDate.of(2012, 12, 1));
        assertThat(dates.get(1).toLocalDate()).isEqualTo(LocalDate.of(2013, 1, 1));
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> jdbc.update(
                "insert into monthly_cash_flow_details (month_year, cash_flow_id) values (date '2012-12-01', null)"))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @ParameterizedTest(name = "[{index}] {0}")
    @DisplayName("TC-CF-063 OP9 請求不合法回 400 且不寫入")
    @ValueSource(strings = {"{\"totalCapital\":123,\"totalLiability\":456}", "not json",
        "{\"monthlyCashFlows\":[{\"month\":\"2012-13-45\",\"revenue\":1,\"expense\":1}],\"totalCapital\":1}"})
    void tc063(String content) throws Exception {
        MvcResult r = post(BASE, content);
        assertThat(status(r)).isEqualTo(400);
        assertThat(body(r).get("error").asString()).isEqualTo("BAD_REQUEST");
        assertThat(count("cash_flow")).isZero();
    }

    @Test
    @DisplayName("TC-CF-073 OP9 備註超過 300 回 400，不新增資料")
    void tc073() throws Exception {
        MvcResult r = post(BASE, save(arr(monthWithNotes("2012-12-01", 100, 40, "a".repeat(301))), 123, 456));
        assertThat(status(r)).isEqualTo(400);
        JsonNode b = body(r);
        assertThat(b.get("error").asString()).isEqualTo("BAD_REQUEST");
        assertThat(count("cash_flow")).isZero();
    }
}
