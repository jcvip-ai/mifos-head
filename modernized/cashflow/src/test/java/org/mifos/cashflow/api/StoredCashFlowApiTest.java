package org.mifos.cashflow.api;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;

@SpringBootTest
@AutoConfigureMockMvc
class StoredCashFlowApiTest extends ApiTestBase {

    @Autowired
    private JdbcTemplate jdbc;

    private int save(String detail) throws Exception {
        String json = body(post("/cashflows", "{'cashFlowDetail':" + detail + "}")
                .andExpect(status().isCreated()).andExpect(jsonPath("$.id").isNumber()));
        return ((Number) JsonPath.read(json, "$.id")).intValue();
    }

    private String load(int id) throws Exception {
        return body(get("/cashflows/" + id).andExpect(status().isOk()));
    }

    @Test @DisplayName("TC-CF-062 save returns an integer id and capital round trips")
    void tc062() throws Exception {
        int id = save(det(123, 456, m("2012-05-01", 100, 10)));
        String json = load(id);
        assertEquals(123.0, num(json, "$.cashFlowDetail.totalCapital"));
        assertEquals(456.0, num(json, "$.cashFlowDetail.totalLiability"));
    }

    @Test @DisplayName("TC-CF-063 capital and liability are read back")
    void tc063() throws Exception {
        String json = load(save(det(123, 456, m("2012-05-01", 100, 10), m("2012-06-01", 50, 0))));
        assertEquals(123.0, num(json, "$.cashFlowDetail.totalCapital"));
        assertEquals(456.0, num(json, "$.cashFlowDetail.totalLiability"));
    }

    @Test @DisplayName("TC-CF-064 empty month list is stored without capital and liability")
    void tc064() throws Exception {
        int id = save(det(123, 456));
        get("/cashflows/" + id).andExpect(status().isOk())
                .andExpect(jsonPath("$.cashFlowDetail.monthlyCashFlows", hasSize(0)))
                .andExpect(jsonPath("$.cashFlowDetail.totalCapital").value(nullValue()))
                .andExpect(jsonPath("$.cashFlowDetail.totalLiability").value(nullValue()));
    }

    @Test @DisplayName("TC-CF-065 table and column names follow the legacy schema")
    void tc065() throws Exception {
        String json = load(save(det(123, 456, m("2012-05-01", 100, 10))));
        assertEquals(100.0, num(json, "$.cashFlowDetail.monthlyCashFlows[0].revenue"));
        List<Map<String, Object>> cols = jdbc.queryForList(
                "select table_name, column_name, is_nullable from information_schema.columns");
        assertColumns(cols, "cash_flow", "id", "capital", "liability");
        assertColumns(cols, "monthly_cash_flow_details", "id", "month_year", "revenue", "expenses", "notes", "cash_flow_id");
        assertTrue(cols.stream().anyMatch(c -> "MONTHLY_CASH_FLOW_DETAILS".equalsIgnoreCase((String) c.get("TABLE_NAME"))
                && "CASH_FLOW_ID".equalsIgnoreCase((String) c.get("COLUMN_NAME"))
                && "NO".equalsIgnoreCase((String) c.get("IS_NULLABLE"))));
    }

    private static void assertColumns(List<Map<String, Object>> cols, String table, String... names) {
        for (String n : names) {
            assertTrue(cols.stream().anyMatch(c -> table.equalsIgnoreCase((String) c.get("TABLE_NAME"))
                    && n.equalsIgnoreCase((String) c.get("COLUMN_NAME"))), table + "." + n);
        }
    }

    @Test @DisplayName("TC-CF-066 read back, not found and bad id")
    void tc066() throws Exception {
        int id = save(det(123, 456, m("2012-05-01", 100, 10)));
        get("/cashflows/" + id).andExpect(status().isOk())
                .andExpect(jsonPath("$.cashFlowDetail.monthlyCashFlows", hasSize(1)))
                .andExpect(jsonPath("$.cashFlowDetail.monthlyCashFlows[0].monthDate").value("2012-05-01"))
                .andExpect(jsonPath("$.cashFlowDetail.monthlyCashFlows[0].expense").value(10.0));
        get("/cashflows/999999").andExpect(status().isNotFound());
        get("/cashflows/abc").andExpect(status().isBadRequest());
    }

    @Test @DisplayName("TC-CF-084 save with null monthlyCashFlows is 400")
    void tc084() throws Exception {
        post("/cashflows", "{'cashFlowDetail':{'totalCapital':1}}").andExpect(status().isBadRequest());
    }

    @Test @DisplayName("TC-CF-085 save with a null month element is 400")
    void tc085() throws Exception {
        post("/cashflows", "{'cashFlowDetail':" + det(1, 1, "null") + "}").andExpect(status().isBadRequest());
    }

    @Test @DisplayName("TC-CF-086 save with null monthDate or null detail is 400")
    void tc086() throws Exception {
        post("/cashflows", "{'cashFlowDetail':" + det(1, 1, "{'revenue':1,'expense':1}") + "}").andExpect(status().isBadRequest());
        post("/cashflows", "{}").andExpect(status().isBadRequest());
    }

    @Test @DisplayName("TC-CF-087 save does not run business validation")
    void tc087() throws Exception {
        post("/cashflows", "{'cashFlowDetail':" + det(-5, -1, m("2012-05-01", null, null)) + "}")
                .andExpect(status().isCreated()).andExpect(jsonPath("$.id").isNumber());
    }

    @Test @DisplayName("TC-CF-099 save with notes longer than 300 characters is 400")
    void tc099() throws Exception {
        post("/cashflows", "{'cashFlowDetail':" + det(1, 1, mn("2012-05-01", 1, 1, "z".repeat(301))) + "}")
                .andExpect(status().isBadRequest());
        post("/cashflows", "{'cashFlowDetail':" + det(1, 1, mn("2012-05-01", 1, 1, "z".repeat(300))) + "}")
                .andExpect(status().isCreated());
    }
}
