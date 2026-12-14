package org.mifos.cashflow.api;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;

/** CAT part 2: structural errors (400) of the calculation endpoints. */
@SpringBootTest
@AutoConfigureMockMvc
class CashFlowApiBadRequestTest extends ApiTestBase {

    private static final String MD = "/cashflow/monthly-details";
    private static final String TR = "/cashflow/transform";

    private static String d(String detail) {
        return "{'cashFlowDetail':" + detail + "}";
    }

    @Test @DisplayName("TC-CF-074 monthly-details month revenue null")
    void tc074() throws Exception {
        post(MD, details("2012-06-15", 1000, det(1, 1, m("2012-05-01", null, 10)))).andExpect(status().isBadRequest());
    }

    @Test @DisplayName("TC-CF-075 monthly-details month expense null")
    void tc075() throws Exception {
        post(MD, details("2012-06-15", 1000, det(1, 1, m("2012-05-01", 10, null)))).andExpect(status().isBadRequest());
    }

    @Test @DisplayName("TC-CF-076 monthly-details monthDate null")
    void tc076() throws Exception {
        post(MD, details("2012-06-15", 1000, det(1, 1, "{'revenue':1,'expense':1}"))).andExpect(status().isBadRequest());
    }

    @Test @DisplayName("TC-CF-077 monthly-details loan null with month on or after disbursement")
    void tc077() throws Exception {
        post(MD, "{'disbursementDate':'2012-06-15','cashFlowDetail':" + det(1, 1, m("2012-06-01", 10, 5)) + "}")
                .andExpect(status().isBadRequest());
    }

    @Test @DisplayName("TC-CF-078 repayment capacity loan amount missing")
    void tc078() throws Exception {
        post("/cashflow/repayment-capacity", "{'totalRevenues':1,'totalExpenses':1,'totalInstallmentAmount':10}")
                .andExpect(status().isBadRequest());
    }

    @Test @DisplayName("TC-CF-079 transform month expense null")
    void tc079() throws Exception {
        post(TR, d(det(1, 1, m("2012-05-01", 10, null)))).andExpect(status().isBadRequest());
    }

    @Test @DisplayName("TC-CF-080 transform monthDate null")
    void tc080() throws Exception {
        post(TR, d(det(1, 1, "{'revenue':1,'expense':1}"))).andExpect(status().isBadRequest());
    }

    @Test @DisplayName("TC-CF-081 transform monthlyCashFlows null")
    void tc081() throws Exception {
        post(TR, d("{'totalCapital':1,'totalLiability':1}")).andExpect(status().isBadRequest());
    }

    @Test @DisplayName("TC-CF-082 months request missing fields")
    void tc082() throws Exception {
        post("/cashflow/months", "{'startMonth':1,'numberOfMonths':3}").andExpect(status().isBadRequest());
        post("/cashflow/months", "{'startYear':2012,'startMonth':null,'numberOfMonths':3}").andExpect(status().isBadRequest());
        post("/cashflow/months", "{'startYear':2012,'startMonth':1}").andExpect(status().isBadRequest());
    }

    @Test @DisplayName("TC-CF-083 boundary request missing or malformed dates")
    void tc083() throws Exception {
        post("/cashflow/boundary", "{'lastDueDate':'2010-01-01'}").andExpect(status().isBadRequest());
        post("/cashflow/boundary", "{'firstDueDate':'2010-01-01'}").andExpect(status().isBadRequest());
        post("/cashflow/boundary", "{'firstDueDate':'abc','lastDueDate':'2010-01-01'}").andExpect(status().isBadRequest());
    }

    @Test @DisplayName("TC-CF-091 monthly-details with detail but null monthlyCashFlows")
    void tc091() throws Exception {
        post(MD, "{'disbursementDate':'2012-06-15','loanAmount':1000,'cashFlowDetail':{'totalCapital':1}}")
                .andExpect(status().isBadRequest());
    }

    @Test @DisplayName("TC-CF-092 transform shared example with May revenue null")
    void tc092() throws Exception {
        post(TR, d(det(123, 456, m("2012-05-01", null, 10), m("2012-06-01", 50, 0), m("2012-07-01", 0, 0))))
                .andExpect(status().isBadRequest());
    }
}
