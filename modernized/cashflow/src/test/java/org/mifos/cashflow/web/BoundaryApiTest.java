package org.mifos.cashflow.web;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class BoundaryApiTest extends ApiTestSupport {

    private void check(String first, String last, int month, int year, int months) throws Exception {
        post("/api/cashflow/boundary", obj("firstInstallmentDate", q(first), "lastInstallmentDate", q(last)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.startMonth").value(month))
                .andExpect(jsonPath("$.startYear").value(year))
                .andExpect(jsonPath("$.numberOfMonths").value(months));
    }

    @Test
    @DisplayName("TC-CF-001 same first and last date -> 11/2009/3")
    void sameDates() throws Exception {
        check("2009-12-31", "2009-12-31", 11, 2009, 3);
    }

    @Test
    @DisplayName("TC-CF-002 extreme days of month -> 11/2009/3")
    void extremeDays() throws Exception {
        check("2009-12-01", "2009-12-31", 11, 2009, 3);
    }

    @Test
    @DisplayName("TC-CF-003 dates spanning years -> 11/2009/4")
    void spanYears() throws Exception {
        check("2009-12-01", "2010-01-01", 11, 2009, 4);
    }

    @Test
    @DisplayName("TC-CF-004 spanning years with extreme days -> 11/2009/4")
    void spanYearsExtreme() throws Exception {
        check("2009-12-01", "2010-01-31", 11, 2009, 4);
    }

    @Test
    @DisplayName("TC-CF-005 days in the middle -> 11/2009/4")
    void daysInMiddle() throws Exception {
        check("2009-12-31", "2010-01-07", 11, 2009, 4);
    }

    @ParameterizedTest(name = "{0} / {1}")
    @CsvSource({"2010-03-15,2009-12-15,2,2010,0", "2010-05-15,2009-12-15,4,2010,-2"})
    @DisplayName("TC-CF-006 last installment before first -> 200 with zero or negative month count")
    void lastBeforeFirst(String first, String last, int month, int year, int months) throws Exception {
        check(first, last, month, year, months);
    }

    @Test
    @DisplayName("TC-CF-007 month-end same date -> 12/2009/3")
    void monthEndSame() throws Exception {
        check("2010-01-31", "2010-01-31", 12, 2009, 3);
    }
}
