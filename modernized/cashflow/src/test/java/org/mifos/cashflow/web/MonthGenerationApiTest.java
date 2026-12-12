package org.mifos.cashflow.web;

import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
class MonthGenerationApiTest extends ApiTestSupport {

    private ResultActions months(String year, String month, String n) throws Exception {
        return post("/api/cashflow/months", obj("startYear", year, "startMonth", month, "numberOfMonths", n));
    }

    @Test
    @DisplayName("TC-CF-008 generate three months from 2012-12")
    void generate() throws Exception {
        months("2012", "12", "3").andExpect(status().isOk())
                .andExpect(jsonPath("$.monthlyCashFlows.length()").value(3))
                .andExpect(jsonPath("$.monthlyCashFlows[0].month").value("2012-12-01"))
                .andExpect(jsonPath("$.monthlyCashFlows[1].month").value("2013-01-01"))
                .andExpect(jsonPath("$.monthlyCashFlows[2].month").value("2013-02-01"))
                .andExpect(jsonPath("$.monthlyCashFlows[0].revenue").value(nullValue()))
                .andExpect(jsonPath("$.monthlyCashFlows[0].expense").value(nullValue()))
                .andExpect(jsonPath("$.monthlyCashFlows[0].notes").value(nullValue()))
                .andExpect(jsonPath("$.monthlyCashFlows[0].cumulativeCashFlow").doesNotExist())
                .andExpect(jsonPath("$.totalCapital").value(nullValue()))
                .andExpect(jsonPath("$.totalLiability").value(nullValue()));
    }

    @ParameterizedTest(name = "n={0} -> {1} entries")
    @CsvSource({"2.5,3", "3,3", "0,0", "-2,0"})
    @DisplayName("TC-CF-009 entry count follows i < numberOfMonths")
    void countByNumber(String n, int count) throws Exception {
        months("2012", "1", n).andExpect(status().isOk())
                .andExpect(jsonPath("$.monthlyCashFlows.length()").value(count));
    }

    @ParameterizedTest(name = "startMonth={0}")
    @CsvSource({"0", "13"})
    @DisplayName("TC-CF-010 start month out of range -> 400")
    void startMonthOutOfRange(String startMonth) throws Exception {
        expect400(months("2012", startMonth, "3"));
    }

    static Stream<Arguments> maxCases() {
        String e3 = "/api/cashflow/forms/prepare";
        String e4 = "/api/cashflow/forms/retrieve";
        return Stream.of(
                Arguments.of("/api/cashflow/months", obj("startYear", "2012", "startMonth", "1", "numberOfMonths", "600"), 600),
                Arguments.of("/api/cashflow/months", obj("startYear", "2012", "startMonth", "1", "numberOfMonths", "600.5"), -1),
                Arguments.of(e3, prepare("600"), 600),
                Arguments.of(e3, prepare("601"), -1),
                Arguments.of(e4, retrieve("2061-10-15"), 600),
                Arguments.of(e4, retrieve("2061-11-15"), -1));
    }

    private static String prepare(String n) {
        return obj("startYear", "2012", "startMonth", "1", "noOfMonths", n, "captureCapitalLiabilityInfo", "false");
    }

    private static String retrieve(String last) {
        return obj("firstInstallmentDate", q("2012-01-15"), "lastInstallmentDate", q(last),
                "captureCapitalLiabilityInfo", "false");
    }

    @ParameterizedTest(name = "{0} -> {2}")
    @MethodSource("maxCases")
    @DisplayName("TC-CF-011 default cashflow.max-months=600 on E2, E3, E4")
    void maxMonthsDefault(String path, String body, int expected) throws Exception {
        ResultActions r = post(path, body);
        if (expected < 0) {
            expect400(r);
        } else {
            r.andExpect(status().isOk()).andExpect(jsonPath("$.monthlyCashFlows.length()").value(expected));
        }
    }

    @ParameterizedTest(name = "flag={0} loan={1} ratio={2}")
    @CsvSource({"false,,", "true,1000,50"})
    @DisplayName("TC-CF-055 prepare form returns six fields")
    void prepareForm(String flag, String loan, String ratio) throws Exception {
        ResultActions r = post("/api/cashflow/forms/prepare", obj("startYear", "2012", "startMonth", "1",
                "noOfMonths", "12", "loanAmount", loan, "indebtednessRatio", ratio, "captureCapitalLiabilityInfo", flag))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.monthlyCashFlows.length()").value(12))
                .andExpect(jsonPath("$.monthlyCashFlows[0].month").value("2012-01-01"))
                .andExpect(jsonPath("$.monthlyCashFlows[11].month").value("2012-12-01"))
                .andExpect(jsonPath("$.monthlyCashFlows[5].revenue").value(nullValue()))
                .andExpect(jsonPath("$.monthlyCashFlows[5].expense").value(nullValue()))
                .andExpect(jsonPath("$.monthlyCashFlows[5].notes").value(nullValue()))
                .andExpect(jsonPath("$.monthlyCashFlows[5].cumulativeCashFlow").doesNotExist())
                .andExpect(jsonPath("$.totalCapital").value(nullValue()))
                .andExpect(jsonPath("$.totalLiability").value(nullValue()))
                .andExpect(jsonPath("$.captureCapitalLiabilityInfo").value(Boolean.parseBoolean(flag)));
        if (loan == null) {
            r.andExpect(jsonPath("$.loanAmount").value(nullValue()))
                    .andExpect(jsonPath("$.indebtednessRatio").value(nullValue()));
        } else {
            assertNum(r, "$.loanAmount", loan);
            assertNum(r, "$.indebtednessRatio", ratio);
        }
    }

    @ParameterizedTest(name = "{0} / {1}")
    @CsvSource({"2009-12-31,2009-12-31,3", "2010-03-15,2009-12-15,0"})
    @DisplayName("TC-CF-057 retrieve form from installment dates")
    void retrieveForm(String first, String last, int count) throws Exception {
        ResultActions r = post("/api/cashflow/forms/retrieve", obj("firstInstallmentDate", q(first),
                "lastInstallmentDate", q(last), "captureCapitalLiabilityInfo", "false", "repaymentCapacity", "99.9"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.monthlyCashFlows.length()").value(count))
                .andExpect(jsonPath("$.totalCapital").value(nullValue()))
                .andExpect(jsonPath("$.totalLiability").value(nullValue()));
        if (count == 3) {
            r.andExpect(jsonPath("$.monthlyCashFlows[0].month").value("2009-11-01"))
                    .andExpect(jsonPath("$.monthlyCashFlows[1].month").value("2009-12-01"))
                    .andExpect(jsonPath("$.monthlyCashFlows[2].month").value("2010-01-01"))
                    .andExpect(jsonPath("$.monthlyCashFlows[0].cumulativeCashFlow").doesNotExist());
        }
    }
}
