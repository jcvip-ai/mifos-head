package org.mifos.cashflow.web;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

@SpringBootTest
@AutoConfigureMockMvc
class BoundaryApiTest {
    @Autowired
    MockMvc mvc;

    private void boundary(String first, String last, int month, int year, int n) throws Exception {
        mvc.perform(MockMvcRequestBuilders.post("/api/cashflow/boundary").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstInstallmentDate\":\"" + first + "\",\"lastInstallmentDate\":\"" + last + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.startMonth").value(month))
                .andExpect(jsonPath("$.startYear").value(year))
                .andExpect(jsonPath("$.numberOfMonths").value(n));
    }

    @Test
    @DisplayName("TC-CF-001 E1 首末期同日 2009-12-31 → 11/2009/3")
    void sameDates() throws Exception {
        boundary("2009-12-31", "2009-12-31", 11, 2009, 3);
    }

    @Test
    @DisplayName("TC-CF-002 E1 2009-12-01/2009-12-31 → 11/2009/3")
    void extremeDays() throws Exception {
        boundary("2009-12-01", "2009-12-31", 11, 2009, 3);
    }

    @Test
    @DisplayName("TC-CF-003 E1 2009-12-01/2010-01-01 → 11/2009/4")
    void spanYears() throws Exception {
        boundary("2009-12-01", "2010-01-01", 11, 2009, 4);
    }

    @Test
    @DisplayName("TC-CF-004 E1 2009-12-01/2010-01-31 → 11/2009/4")
    void spanYearsExtreme() throws Exception {
        boundary("2009-12-01", "2010-01-31", 11, 2009, 4);
    }

    @Test
    @DisplayName("TC-CF-005 E1 2009-12-31/2010-01-07 → 11/2009/4")
    void daysInMiddle() throws Exception {
        boundary("2009-12-31", "2010-01-07", 11, 2009, 4);
    }

    @ParameterizedTest(name = "{0}/{1} → {2}/{3}/{4}")
    @CsvSource({"2010-03-15,2009-12-15,2,2010,0", "2010-05-15,2009-12-15,4,2010,-2"})
    @DisplayName("TC-CF-006 E1 末期早於首期不報錯")
    void lastBeforeFirst(String first, String last, int month, int year, int n) throws Exception {
        boundary(first, last, month, year, n);
    }

    @Test
    @DisplayName("TC-CF-007 E1 2010-01-31/2010-01-31 → 12/2009/3")
    void monthEndSame() throws Exception {
        boundary("2010-01-31", "2010-01-31", 12, 2009, 3);
    }
}
