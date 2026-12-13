package org.mifos.cashflow.web;

import static org.mifos.cashflow.web.TestJson.expect400;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

@SpringBootTest
@AutoConfigureMockMvc
class MonthGenerationApiTest {
    @Autowired
    MockMvc mvc;

    private ResultActions post(String path, String json) throws Exception {
        return mvc.perform(MockMvcRequestBuilders.post(path).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private static String e2(int year, int month, String n) {
        return "{\"startYear\":" + year + ",\"startMonth\":" + month + ",\"numberOfMonths\":" + n + "}";
    }

    @Test
    @DisplayName("TC-CF-008 E2 2012/12/3 → 三個月份，無 cumulativeCashFlow，總額 null")
    void generate() throws Exception {
        post("/api/cashflow/months", e2(2012, 12, "3")).andExpect(status().isOk())
                .andExpect(jsonPath("$.monthlyCashFlows.length()").value(3))
                .andExpect(jsonPath("$.monthlyCashFlows[0].month").value("2012-12-01"))
                .andExpect(jsonPath("$.monthlyCashFlows[1].month").value("2013-01-01"))
                .andExpect(jsonPath("$.monthlyCashFlows[2].month").value("2013-02-01"))
                .andExpect(TestJson.isNull("$.monthlyCashFlows[0].revenue"))
                .andExpect(TestJson.isNull("$.monthlyCashFlows[0].expense"))
                .andExpect(TestJson.isNull("$.monthlyCashFlows[0].notes"))
                .andExpect(jsonPath("$.monthlyCashFlows[0].cumulativeCashFlow").doesNotExist())
                .andExpect(TestJson.isNull("$.totalCapital")).andExpect(TestJson.isNull("$.totalLiability"));
    }

    @ParameterizedTest(name = "n={0} → {1} 筆")
    @CsvSource({"2.5,3", "3,3", "0,0", "-2,0"})
    @DisplayName("TC-CF-009 E2 筆數＝滿足 i<n 的 i 個數")
    void countByNumber(String n, int count) throws Exception {
        post("/api/cashflow/months", e2(2012, 1, n)).andExpect(status().isOk())
                .andExpect(jsonPath("$.monthlyCashFlows.length()").value(count));
    }

    @ParameterizedTest(name = "startMonth={0} → 400")
    @CsvSource({"0", "13"})
    @DisplayName("TC-CF-010 E2 startMonth 越界 → 400")
    void startMonthOutOfRange(int startMonth) throws Exception {
        expect400(post("/api/cashflow/months", e2(2012, startMonth, "3")));
    }

    static Stream<Arguments> maxCases() {
        String e3 = "{\"startYear\":2012,\"startMonth\":1,\"captureCapitalLiabilityInfo\":false,\"noOfMonths\":";
        String e4a = "{\"firstInstallmentDate\":\"2012-01-15\",\"captureCapitalLiabilityInfo\":false,\"lastInstallmentDate\":\"";
        return Stream.of(
                Arguments.of("a E2 n=600", "months", e2(2012, 1, "600"), 600),
                Arguments.of("b E2 n=600.5", "months", e2(2012, 1, "600.5"), 400),
                Arguments.of("c E3 600", "forms/prepare", e3 + "600}", 600),
                Arguments.of("d E3 601", "forms/prepare", e3 + "601}", 400),
                Arguments.of("e E4 2061-10-15", "forms/retrieve", e4a + "2061-10-15\"}", 600),
                Arguments.of("f E4 2061-11-15", "forms/retrieve", e4a + "2061-11-15\"}", 400));
    }

    @ParameterizedTest(name = "{0} → {3}")
    @MethodSource("maxCases")
    @DisplayName("TC-CF-011 預設上限 600（比展開後筆數）")
    void maxMonthsDefault(String label, String path, String body, int expected) throws Exception {
        ResultActions r = post("/api/cashflow/" + path, body);
        if (expected == 400) {
            expect400(r);
        } else {
            r.andExpect(status().isOk()).andExpect(jsonPath("$.monthlyCashFlows.length()").value(expected));
        }
    }

    @ParameterizedTest(name = "flag={0}")
    @CsvSource({"false,null,null", "true,1000,50"})
    @DisplayName("TC-CF-055 E3 prepare 表單六欄皆在，月份 12 筆，不含 cumulativeCashFlow")
    void prepareForm(String flag, String loan, String ratio) throws Exception {
        ResultActions r = post("/api/cashflow/forms/prepare", "{\"startYear\":2012,\"startMonth\":1,\"noOfMonths\":12,"
                + "\"captureCapitalLiabilityInfo\":" + flag + ",\"loanAmount\":" + loan + ",\"indebtednessRatio\":" + ratio + "}");
        r.andExpect(status().isOk()).andExpect(jsonPath("$.monthlyCashFlows.length()").value(12))
                .andExpect(jsonPath("$.monthlyCashFlows[0].month").value("2012-01-01"))
                .andExpect(jsonPath("$.monthlyCashFlows[11].month").value("2012-12-01"))
                .andExpect(TestJson.isNull("$.monthlyCashFlows[5].revenue"))
                .andExpect(TestJson.isNull("$.monthlyCashFlows[5].expense"))
                .andExpect(TestJson.isNull("$.monthlyCashFlows[5].notes"))
                .andExpect(jsonPath("$.monthlyCashFlows[5].cumulativeCashFlow").doesNotExist())
                .andExpect(TestJson.isNull("$.totalCapital")).andExpect(TestJson.isNull("$.totalLiability"))
                .andExpect(jsonPath("$.captureCapitalLiabilityInfo").value(Boolean.parseBoolean(flag)));
        if ("null".equals(loan)) {
            r.andExpect(TestJson.isNull("$.loanAmount")).andExpect(TestJson.isNull("$.indebtednessRatio"));
        } else {
            r.andExpect(TestJson.dec("$.loanAmount", "1000")).andExpect(TestJson.dec("$.indebtednessRatio", "50"));
        }
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("retrieveCases")
    @DisplayName("TC-CF-057 E4 retrieve：邊界展開月份；末期早於首期為空清單")
    void retrieveForm(String label, String first, String last, String extra, String[] months) throws Exception {
        ResultActions r = post("/api/cashflow/forms/retrieve", "{\"firstInstallmentDate\":\"" + first
                + "\",\"lastInstallmentDate\":\"" + last + "\",\"captureCapitalLiabilityInfo\":false" + extra + "}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.monthlyCashFlows.length()").value(months.length));
        for (int i = 0; i < months.length; i++) {
            r.andExpect(jsonPath("$.monthlyCashFlows[" + i + "].month").value(months[i]))
                    .andExpect(jsonPath("$.monthlyCashFlows[" + i + "].cumulativeCashFlow").doesNotExist());
        }
        r.andExpect(TestJson.isNull("$.totalCapital")).andExpect(TestJson.isNull("$.totalLiability"));
    }

    static Stream<Arguments> retrieveCases() {
        return Stream.of(
                Arguments.of("a", "2009-12-31", "2009-12-31", ",\"repaymentCapacity\":99.9",
                        new String[] {"2009-11-01", "2009-12-01", "2010-01-01"}),
                Arguments.of("b", "2010-03-15", "2009-12-15", "", new String[0]));
    }
}
