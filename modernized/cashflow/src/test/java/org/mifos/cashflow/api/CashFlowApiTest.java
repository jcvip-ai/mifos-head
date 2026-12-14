package org.mifos.cashflow.api;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
class CashFlowApiTest extends ApiTestBase {

    private void boundary(String first, String last, int month, int year, int months) throws Exception {
        post("/cashflow/boundary", "{'firstDueDate':'" + first + "','lastDueDate':'" + last + "'}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.startMonth").value(month))
                .andExpect(jsonPath("$.startYear").value(year))
                .andExpect(jsonPath("$.numberOfMonths").value(months));
    }

    private ResultActions months(Object year, Object month, Object n) throws Exception {
        return post("/cashflow/months", "{'startYear':" + year + ",'startMonth':" + month + ",'numberOfMonths':" + n + "}");
    }

    private ResultActions fromDates(String first, String last) throws Exception {
        return post("/cashflow/forms/from-dto", "{'firstDueDate':'" + first + "','lastDueDate':'" + last
                + "','captureCapitalLiabilityInfo':true,'loanAmount':1000,'indebtednessRatio':10}");
    }

    private void maxExceeded(ResultActions r) throws Exception {
        r.andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.errors[0].code").value(MAXM))
                .andExpect(jsonPath("$.errors[0].args[0]").value(600));
    }

    private ResultActions repay(Object rev, Object exp, Object loan, Object inst) throws Exception {
        return post("/cashflow/repayment-capacity", "{'totalRevenues':" + rev + ",'totalExpenses':" + exp
                + ",'loanAmount':" + loan + ",'totalInstallmentAmount':" + inst + "}");
    }

    private ResultActions monthly(String disbursement) throws Exception {
        return post("/cashflow/monthly-details", details(disbursement, 1000, sharedDetail()));
    }

    @Test @DisplayName("TC-CF-001 boundary same start and end date")
    void tc001() throws Exception { boundary("2009-12-31", "2009-12-31", 11, 2009, 3); }

    @Test @DisplayName("TC-CF-002 boundary extreme days of month")
    void tc002() throws Exception { boundary("2009-12-01", "2009-12-31", 11, 2009, 3); }

    @Test @DisplayName("TC-CF-003 boundary spanning years")
    void tc003() throws Exception { boundary("2009-12-01", "2010-01-01", 11, 2009, 4); }

    @Test @DisplayName("TC-CF-004 boundary spanning years and extreme days")
    void tc004() throws Exception { boundary("2009-12-01", "2010-01-31", 11, 2009, 4); }

    @Test @DisplayName("TC-CF-005 boundary days in the middle")
    void tc005() throws Exception { boundary("2009-12-31", "2010-01-07", 11, 2009, 4); }

    @Test @DisplayName("TC-CF-006 boundary last before first")
    void tc006() throws Exception {
        boundary("2010-03-15", "2009-12-01", 2, 2010, 0);
        boundary("2010-04-15", "2009-12-01", 3, 2010, -1);
    }

    @Test @DisplayName("TC-CF-007 months generated from start year, month, count")
    void tc007() throws Exception {
        months(2012, 12, 3).andExpect(status().isOk())
                .andExpect(jsonPath("$.monthlyCashFlows", hasSize(3)))
                .andExpect(jsonPath("$.monthlyCashFlows[0].monthDate").value("2012-12-01"))
                .andExpect(jsonPath("$.monthlyCashFlows[1].monthDate").value("2013-01-01"))
                .andExpect(jsonPath("$.monthlyCashFlows[2].monthDate").value("2013-02-01"))
                .andExpect(jsonPath("$.monthlyCashFlows[0].revenue").value(nullValue()))
                .andExpect(jsonPath("$.monthlyCashFlows[1].expense").value(nullValue()))
                .andExpect(jsonPath("$.monthlyCashFlows[2].notes").value(nullValue()));
    }

    @Test @DisplayName("TC-CF-008 month date is an ISO date without time")
    void tc008() throws Exception {
        String json = body(months(2012, 12, 3));
        assertTrue(json.contains("\"monthDate\":\"2012-12-01\""), json);
        assertFalse(json.contains("T01:"), json);
    }

    @Test @DisplayName("TC-CF-009 zero months gives empty list")
    void tc009() throws Exception {
        months(2012, 1, 0).andExpect(status().isOk()).andExpect(jsonPath("$.monthlyCashFlows", hasSize(0)));
    }

    @Test @DisplayName("TC-CF-010 negative months gives empty list")
    void tc010() throws Exception {
        months(2012, 1, -2).andExpect(status().isOk()).andExpect(jsonPath("$.monthlyCashFlows", hasSize(0)));
    }

    @Test @DisplayName("TC-CF-011 fractional months are rounded up")
    void tc011() throws Exception {
        months(2012, 1, 2.5).andExpect(status().isOk())
                .andExpect(jsonPath("$.monthlyCashFlows", hasSize(3)))
                .andExpect(jsonPath("$.monthlyCashFlows[0].monthDate").value("2012-01-01"))
                .andExpect(jsonPath("$.monthlyCashFlows[1].monthDate").value("2012-02-01"))
                .andExpect(jsonPath("$.monthlyCashFlows[2].monthDate").value("2012-03-01"));
    }

    @Test @DisplayName("TC-CF-012 start month outside 1..12 is rejected with 400")
    void tc012() throws Exception {
        months(2012, 13, 3).andExpect(status().isBadRequest());
        months(2012, 0, 3).andExpect(status().isBadRequest());
    }

    @Test @DisplayName("TC-CF-013 form built from due dates")
    void tc013() throws Exception {
        fromDates("2009-12-31", "2010-01-07").andExpect(status().isOk())
                .andExpect(jsonPath("$.cashFlowDetail.monthlyCashFlows", hasSize(4)))
                .andExpect(jsonPath("$.cashFlowDetail.monthlyCashFlows[0].monthDate").value("2009-11-01"))
                .andExpect(jsonPath("$.cashFlowDetail.monthlyCashFlows[1].monthDate").value("2009-12-01"))
                .andExpect(jsonPath("$.cashFlowDetail.monthlyCashFlows[2].monthDate").value("2010-01-01"))
                .andExpect(jsonPath("$.cashFlowDetail.monthlyCashFlows[3].monthDate").value("2010-02-01"))
                .andExpect(jsonPath("$.loanAmount").value(1000.0))
                .andExpect(jsonPath("$.indebtednessRatio").value(10.0))
                .andExpect(jsonPath("$.cashFlowDetail.totalCapital").value(nullValue()))
                .andExpect(jsonPath("$.cashFlowDetail.totalLiability").value(nullValue()));
        fromDates("2010-03-15", "2009-12-01").andExpect(status().isOk())
                .andExpect(jsonPath("$.cashFlowDetail.monthlyCashFlows", hasSize(0)));
    }

    @Test @DisplayName("TC-CF-014 prepare form from start year, month and count")
    void tc014() throws Exception {
        post("/cashflow/forms/prepare", "{'startYear':2012,'startMonth':1,'noOfMonths':12,"
                + "'captureCapitalLiabilityInfo':true,'loanAmount':1000,'indebtednessRatio':10}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cashFlowDetail.monthlyCashFlows", hasSize(12)))
                .andExpect(jsonPath("$.cashFlowDetail.monthlyCashFlows[0].monthDate").value("2012-01-01"))
                .andExpect(jsonPath("$.cashFlowDetail.monthlyCashFlows[11].monthDate").value("2012-12-01"))
                .andExpect(jsonPath("$.captureCapitalLiabilityInfo").value(true))
                .andExpect(jsonPath("$.loanAmount").value(1000.0))
                .andExpect(jsonPath("$.indebtednessRatio").value(10.0));
    }

    @Test @DisplayName("TC-CF-016 transform without cash flow detail")
    void tc016() throws Exception {
        post("/cashflow/transform", "{}").andExpect(status().isOk())
                .andExpect(jsonPath("$.monthlyCashFlow", hasSize(0)))
                .andExpect(jsonPath("$.totalCapital").value(0))
                .andExpect(jsonPath("$.totalLiability").value(0));
    }

    @Test @DisplayName("TC-CF-017 monthly details without cash flow detail")
    void tc017() throws Exception {
        post("/cashflow/monthly-details", "{'disbursementDate':'2012-06-15','loanAmount':1000}")
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test @DisplayName("TC-CF-018 transform keeps order and field values")
    void tc018() throws Exception {
        post("/cashflow/transform", "{'cashFlowDetail':" + det(null, null,
                mn("2012-05-01", 10, 5, "first"), mn("2012-06-01", 20, 8, null)) + "}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.monthlyCashFlow", hasSize(2)))
                .andExpect(jsonPath("$.monthlyCashFlow[0].monthDate").value("2012-05-01"))
                .andExpect(jsonPath("$.monthlyCashFlow[0].revenue").value(10))
                .andExpect(jsonPath("$.monthlyCashFlow[0].expenses").value(5))
                .andExpect(jsonPath("$.monthlyCashFlow[0].notes").value("first"))
                .andExpect(jsonPath("$.monthlyCashFlow[1].monthDate").value("2012-06-01"))
                .andExpect(jsonPath("$.monthlyCashFlow[1].revenue").value(20))
                .andExpect(jsonPath("$.monthlyCashFlow[1].expenses").value(8))
                .andExpect(jsonPath("$.monthlyCashFlow[1].notes").value(nullValue()));
    }

    @Test @DisplayName("TC-CF-019 600 months is accepted")
    void tc019() throws Exception {
        months(2012, 1, 600).andExpect(status().isOk())
                .andExpect(jsonPath("$.monthlyCashFlows", hasSize(600)))
                .andExpect(jsonPath("$.monthlyCashFlows[599].monthDate").value("2061-12-01"));
    }

    @Test @DisplayName("TC-CF-020 601 months is rejected with 422")
    void tc020() throws Exception {
        months(2012, 1, 601).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.errors[0].code").value(MAXM))
                .andExpect(jsonPath("$.errors[0].args[0]").value(600))
                .andExpect(jsonPath("$.errors[0].message").value("Number of months should not be greater than 600."));
    }

    @Test @DisplayName("TC-CF-021 form from due dates exceeding the maximum")
    void tc021() throws Exception { maxExceeded(fromDates("2000-01-01", "2100-12-31")); }

    @Test @DisplayName("TC-CF-022 prepare form exceeding the maximum")
    void tc022() throws Exception {
        maxExceeded(post("/cashflow/forms/prepare", "{'startYear':2012,'startMonth':1,'noOfMonths':601}"));
    }

    @Test @DisplayName("TC-CF-023 boundary does not check the maximum")
    void tc023() throws Exception { boundary("2000-01-01", "2100-12-31", 12, 1999, 1214); }

    @Test @DisplayName("TC-CF-053 repayment capacity rounds to 2 places")
    void tc053() throws Exception {
        // (1000-500+4395)*100/300 = 1631.666...
        assertEquals(1631.67, num(body(repay(1000, 500, 4395, 300).andExpect(status().isOk())), "$.repaymentCapacity"));
    }

    @Test @DisplayName("TC-CF-054 repayment capacity uses HALF_UP")
    void tc054() throws Exception {
        // (60-10+50)*100/3200 = 3.125 -> 3.13
        assertEquals(3.13, num(body(repay(60, 10, 50, 3200).andExpect(status().isOk())), "$.repaymentCapacity"));
    }

    @Test @DisplayName("TC-CF-055 repayment capacity rejects zero installment and null input")
    void tc055() throws Exception {
        repay(1000, 500, 100, 0).andExpect(status().isBadRequest());
        repay(null, 500, 100, 10).andExpect(status().isBadRequest());
    }

    @Test @DisplayName("TC-CF-056 disbursement month revenue is increased by the loan amount")
    void tc056() throws Exception {
        String json = body(monthly("2012-06-15").andExpect(status().isOk()));
        assertEquals(List.of("100", "1050.0", "0"), nums(json, "revenue"));
        assertEquals(List.of("10", "0", "0"), nums(json, "expenses"));
    }

    @Test @DisplayName("TC-CF-057 cumulative cash flow is increased from the disbursement month")
    void tc057() throws Exception {
        assertEquals(List.of("90", "1140.0", "1140.0"),
                nums(body(monthly("2012-06-15").andExpect(status().isOk())), "cumulativeCashFlow"));
    }

    @Test @DisplayName("TC-CF-058 transform returns unadjusted values")
    void tc058() throws Exception {
        String json = body(post("/cashflow/transform", "{'cashFlowDetail':" + sharedDetail() + "}").andExpect(status().isOk()));
        assertEquals(List.of("90", "140", "140"), nums(json, "cumulativeCashFlow"));
        assertEquals(List.of("100", "50", "0"), nums(json, "revenue"));
        assertEquals(List.of("10", "0", "0"), nums(json, "expenses"));
        assertEquals(123.0, num(json, "$.totalCapital"));
        assertEquals(456.0, num(json, "$.totalLiability"));
    }

    @Test @DisplayName("TC-CF-059 disbursement in June")
    void tc059() throws Exception {
        monthly("2012-06-15").andExpect(status().isOk())
                .andExpect(jsonPath("$[1].revenue").value(1050.0))
                .andExpect(jsonPath("$[1].cumulativeCashFlow").value(1140.0));
    }

    @Test @DisplayName("TC-CF-060 disbursement in May")
    void tc060() throws Exception {
        String json = body(monthly("2012-05-10").andExpect(status().isOk()));
        assertEquals(List.of("1100.0", "50", "0"), nums(json, "revenue"));
        assertEquals(List.of("1090.0", "1140.0", "1140.0"), nums(json, "cumulativeCashFlow"));
    }

    @Test @DisplayName("TC-CF-061 monthly details do not change the input")
    void tc061() throws Exception {
        monthly("2012-06-15").andExpect(status().isOk());
        assertEquals(List.of("90", "140", "140"), nums(body(
                post("/cashflow/transform", "{'cashFlowDetail':" + sharedDetail() + "}").andExpect(status().isOk())),
                "cumulativeCashFlow"));
    }

    @Test @DisplayName("TC-CF-090 prepare form with 12 empty months")
    void tc090() throws Exception {
        post("/cashflow/forms/prepare", "{'startYear':2012,'startMonth':1,'noOfMonths':12,"
                + "'captureCapitalLiabilityInfo':true,'loanAmount':1000,'indebtednessRatio':10}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cashFlowDetail.monthlyCashFlows", hasSize(12)))
                .andExpect(jsonPath("$.cashFlowDetail.monthlyCashFlows[0].monthDate").value("2012-01-01"))
                .andExpect(jsonPath("$.cashFlowDetail.monthlyCashFlows[11].monthDate").value("2012-12-01"))
                .andExpect(jsonPath("$.cashFlowDetail.monthlyCashFlows[5].revenue").value(nullValue()))
                .andExpect(jsonPath("$.cashFlowDetail.monthlyCashFlows[5].expense").value(nullValue()))
                .andExpect(jsonPath("$.cashFlowDetail.monthlyCashFlows[5].notes").value(nullValue()))
                .andExpect(jsonPath("$.captureCapitalLiabilityInfo").value(true))
                .andExpect(jsonPath("$.loanAmount").value(1000.0))
                .andExpect(jsonPath("$.indebtednessRatio").value(10.0));
    }
}
