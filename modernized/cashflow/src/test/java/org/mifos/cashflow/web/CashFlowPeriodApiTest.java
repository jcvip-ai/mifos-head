package org.mifos.cashflow.web;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CashFlowPeriodApiTest {
    private static final String BAD = "cashFlow.request.invalid";

    @Autowired
    private MockMvc mvc;

    private ResultActions post(String url, String body) throws Exception {
        return mvc.perform(MockMvcRequestBuilders.post(url).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private void bad(ResultActions r) throws Exception {
        r.andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.length()").value(1))
                .andExpect(jsonPath("$.errors[0].code").value(BAD));
    }

    private void bounds(String first, String last, int month, int year, int months) throws Exception {
        post("/api/cashflow/boundaries", "{\"firstDueDate\":\"" + first + "\",\"lastDueDate\":\"" + last + "\"}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.startMonth").value(month))
                .andExpect(jsonPath("$.startYear").value(year)).andExpect(jsonPath("$.numberOfMonths").value(months));
    }

    private ResultActions months(String year, String month, String n) throws Exception {
        return post("/api/cashflow/months", "{\"startYear\":" + year + ",\"startMonth\":" + month
                + ",\"numberOfMonths\":" + n + "}");
    }

    private ResultActions formByMonths(String year, String month, String n) throws Exception {
        return post("/api/cashflow/forms/by-months", "{\"startYear\":" + year + ",\"startMonth\":" + month
                + ",\"numberOfMonths\":" + n + ",\"loanAmount\":1234,\"indebtednessRatio\":12,"
                + "\"captureCapitalLiabilityInfo\":true}");
    }

    private ResultActions formByDueDates(String first, String last, String extra) throws Exception {
        return post("/api/cashflow/forms/by-due-dates", "{\"firstDueDate\":\"" + first + "\",\"lastDueDate\":\""
                + last + "\",\"loanAmount\":1000,\"indebtednessRatio\":12,\"captureCapitalLiabilityInfo\":true"
                + extra + "}");
    }

    @Test @Tag("FR2") @Tag("BR-CF-002")
    @DisplayName("TC-CF-001 boundaries with same start and end dates")
    void tc001() throws Exception {
        bounds("2009-12-31", "2009-12-31", 11, 2009, 3);
    }

    @Test @Tag("FR2") @Tag("BR-CF-002")
    @DisplayName("TC-CF-002 boundaries with extreme days of months")
    void tc002() throws Exception {
        bounds("2009-12-01", "2009-12-31", 11, 2009, 3);
    }

    @Test @Tag("FR2") @Tag("BR-CF-002")
    @DisplayName("TC-CF-003 boundaries for dates spanning multiple years")
    void tc003() throws Exception {
        bounds("2009-12-01", "2010-01-01", 11, 2009, 4);
    }

    @Test @Tag("FR2") @Tag("BR-CF-002")
    @DisplayName("TC-CF-004 boundaries for dates spanning multiple years and extreme days")
    void tc004() throws Exception {
        bounds("2009-12-01", "2010-01-31", 11, 2009, 4);
    }

    @Test @Tag("FR2") @Tag("BR-CF-002")
    @DisplayName("TC-CF-005 boundaries for days in middle")
    void tc005() throws Exception {
        bounds("2009-12-31", "2010-01-07", 11, 2009, 4);
    }

    @Test @Tag("FR1") @Tag("BR-CF-001")
    @DisplayName("TC-CF-006 cashFlowFor 2012-12 three months")
    void tc006() throws Exception {
        months("2012", "12", "3").andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].month").value("2012-12-01"))
                .andExpect(jsonPath("$[1].month").value("2013-01-01"))
                .andExpect(jsonPath("$[2].month").value("2013-02-01"));
    }

    @Test @Tag("FR3") @Tag("BR-CF-019")
    @DisplayName("TC-CF-007 prepare cash flow form by year, month and months")
    void tc007() throws Exception {
        ResultActions r = formByMonths("2012", "1", "12").andExpect(status().isOk())
                .andExpect(jsonPath("$.monthlyCashFlows.length()").value(12))
                .andExpect(jsonPath("$.loanAmount").value(1234))
                .andExpect(jsonPath("$.indebtednessRatio").value(12.0))
                .andExpect(jsonPath("$.captureCapitalLiabilityInfo").value(true));
        for (int i = 1; i <= 12; i++) {
            r.andExpect(jsonPath("$.monthlyCashFlows[" + (i - 1) + "].month").value(String.format("2012-%02d-01", i)));
        }
    }

    @Test @Tag("FR1") @Tag("BR-CF-001")
    @DisplayName("TC-CF-008 months are plain dates with empty amounts")
    void tc008() throws Exception {
        ResultActions r = months("2012", "12", "3").andExpect(status().isOk())
                .andExpect(jsonPath("$[0].month").value("2012-12-01"));
        for (int i = 0; i < 3; i++) {
            r.andExpect(jsonPath("$[" + i + "].revenue").doesNotExist())
                    .andExpect(jsonPath("$[" + i + "].expense").doesNotExist())
                    .andExpect(jsonPath("$[" + i + "].notes").doesNotExist());
        }
    }

    @Test @Tag("FR1") @Tag("BR-CF-001")
    @DisplayName("TC-CF-009 zero, negative and fractional number of months")
    void tc009() throws Exception {
        months("2012", "12", "0").andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        months("2012", "12", "-1").andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        months("2012", "12", "2.5").andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].month").value("2012-12-01"))
                .andExpect(jsonPath("$[1].month").value("2013-01-01"))
                .andExpect(jsonPath("$[2].month").value("2013-02-01"));
    }

    @Test @Tag("FR2") @Tag("BR-CF-002")
    @DisplayName("TC-CF-010 boundaries with different last day")
    void tc010() throws Exception {
        bounds("2009-12-31", "2010-01-31", 11, 2009, 4);
    }

    @Test @Tag("FR2.1") @Tag("BR-CF-002") @Tag("BR-CF-001")
    @DisplayName("TC-CF-011 last due date before first due date")
    void tc011() throws Exception {
        bounds("2010-05-10", "2009-12-10", 4, 2010, -2);
        formByDueDates("2010-05-10", "2009-12-10", "").andExpect(status().isOk())
                .andExpect(jsonPath("$.monthlyCashFlows.length()").value(0));
    }

    @Test @Tag("FR3.1") @Tag("BR-CF-018")
    @DisplayName("TC-CF-012 prepare cash flow form by due dates")
    void tc012() throws Exception {
        ResultActions r = formByDueDates("2009-12-31", "2010-01-07", ",\"repaymentCapacity\":999")
                .andExpect(status().isOk()).andExpect(jsonPath("$.monthlyCashFlows.length()").value(4))
                .andExpect(jsonPath("$.monthlyCashFlows[0].month").value("2009-11-01"))
                .andExpect(jsonPath("$.monthlyCashFlows[1].month").value("2009-12-01"))
                .andExpect(jsonPath("$.monthlyCashFlows[2].month").value("2010-01-01"))
                .andExpect(jsonPath("$.monthlyCashFlows[3].month").value("2010-02-01"))
                .andExpect(jsonPath("$.captureCapitalLiabilityInfo").value(true))
                .andExpect(jsonPath("$.loanAmount").value(1000))
                .andExpect(jsonPath("$.indebtednessRatio").value(12.0))
                .andExpect(jsonPath("$.repaymentCapacity").doesNotExist());
        for (int i = 0; i < 4; i++) {
            r.andExpect(jsonPath("$.monthlyCashFlows[" + i + "].revenue").doesNotExist())
                    .andExpect(jsonPath("$.monthlyCashFlows[" + i + "].expense").doesNotExist())
                    .andExpect(jsonPath("$.monthlyCashFlows[" + i + "].notes").doesNotExist());
        }
    }

    @Test @Tag("FR20.1") @Tag("BR-CF-001")
    @DisplayName("TC-CF-013 start month outside 1..12")
    void tc013() throws Exception {
        bad(months("2012", "0", "3"));
        bad(months("2012", "13", "3"));
    }

    @Test @Tag("FR20.2") @Tag("BR-CF-001")
    @DisplayName("TC-CF-014 number of months upper limit")
    void tc014() throws Exception {
        bad(months("2012", "1", "601"));
        months("2012", "1", "600").andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(600));
        bad(months("2012", "1", "600.5"));
        bad(formByMonths("2012", "1", "601"));
        bad(formByDueDates("2010-01-15", "2060-02-15", ""));
    }

    @Test @Tag("BR1.3")
    @DisplayName("TC-CF-058 start month check also applies to form by months")
    void tc058() throws Exception {
        bad(formByMonths("2012", "0", "12"));
        bad(formByMonths("2012", "13", "12"));
    }

    @Test @Tag("BR6.3") @Tag("BR1.1")
    @DisplayName("TC-CF-062 date overflow is a bad request, not an internal error")
    void tc062() throws Exception {
        bad(months("999999999", "12", "3"));
    }
}
