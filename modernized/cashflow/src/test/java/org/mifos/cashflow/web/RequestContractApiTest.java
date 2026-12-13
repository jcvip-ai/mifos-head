package org.mifos.cashflow.web;

import static org.mifos.cashflow.web.TestJson.expect400;

import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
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
class RequestContractApiTest {
    @Autowired
    MockMvc mvc;

    private ResultActions post(String path, String json) throws Exception {
        var req = MockMvcRequestBuilders.post("/api/cashflow/" + path).contentType(MediaType.APPLICATION_JSON);
        return mvc.perform(json == null ? req : req.content(json));
    }

    private static Arguments c(int no, String path, String body) {
        return Arguments.of(no, path, body);
    }

    static Stream<Arguments> cases() {
        String ok = "{\"month\":\"2012-05-01\",\"revenue\":1,\"expense\":1}";
        String noMonth = "{\"revenue\":1,\"expense\":1}";
        String d = "\"firstInstallmentDate\":\"2009-12-01\",\"lastInstallmentDate\":\"2009-12-31\"";
        return Stream.of(
                c(1, "boundary", "{\"firstInstallmentDate\":\"2009-12-01\"}"),
                c(2, "boundary", "{\"firstInstallmentDate\":\"2009-02-30\",\"lastInstallmentDate\":\"2009-12-31\"}"),
                c(3, "months", "{\"startYear\":2012,\"startMonth\":1,\"numberOfMonths\":\"abc\"}"),
                c(4, "months", "{\"startMonth\":1,\"numberOfMonths\":3}"),
                c(5, "forms/prepare", "{\"startYear\":2012,\"startMonth\":1,\"noOfMonths\":3}"),
                c(6, "forms/prepare", "{\"startYear\":2012,\"startMonth\":13,\"noOfMonths\":3,\"captureCapitalLiabilityInfo\":false}"),
                c(7, "forms/retrieve", "{" + d + "}"),
                c(8, "forms/retrieve", "{\"lastInstallmentDate\":\"2009-12-31\",\"captureCapitalLiabilityInfo\":false}"),
                c(9, "validate", "{\"monthlyCashFlows\":[" + ok + "]}"),
                c(10, "validate", "{\"captureCapitalLiabilityInfo\":false,\"monthlyCashFlows\":[null]}"),
                c(11, "validate", "{\"captureCapitalLiabilityInfo\":false,\"monthlyCashFlows\":[" + noMonth + "]}"),
                c(12, "monthly-details", "{\"loanAmount\":1000,\"monthlyCashFlows\":[" + ok + "]}"),
                c(13, "monthly-details", "{\"disbursementDate\":\"2012-02-15\",\"loanAmount\":1000,\"monthlyCashFlows\":[null]}"),
                c(14, "monthly-details", "{\"disbursementDate\":\"2012-02-15\",\"loanAmount\":1000,\"monthlyCashFlows\":[" + noMonth + "]}"),
                c(15, "loan-account-cash-flow", "{\"monthlyCashFlows\":[null]}"),
                c(16, "loan-account-cash-flow", "{\"monthlyCashFlows\":[" + noMonth + "]}"),
                c(17, "repayment-capacity", "{\"totalRevenues\":55,\"totalExpenses\":76,\"loanAmount\":1000}"),
                c(18, "repayment-capacity", "{\"totalRevenues\":55,\"totalExpenses\":76,\"totalInstallmentAmount\":60}"),
                c(19, "total-balance", "{\"totalRevenues\":55}"),
                c(20, "boundary", null),
                c(21, "validate", null),
                c(22, "repayment-capacity", null),
                c(23, "save", "{"));
    }

    @ParameterizedTest(name = "子案例 {0}：{1}")
    @MethodSource("cases")
    @DisplayName("TC-CF-060 結構欄位缺漏、格式錯誤、無 body、JSON 錯誤 → 400")
    void structuralFields(int no, String path, String body) throws Exception {
        expect400(post(path, body));
    }

    @Test
    @DisplayName("TC-CF-067 金額欄位型別錯誤 → 400")
    void amountWrongType() throws Exception {
        expect400(post("validate", "{\"captureCapitalLiabilityInfo\":false,\"monthlyCashFlows\":"
                + "[{\"month\":\"2012-05-01\",\"revenue\":\"abc\",\"expense\":5}]}"));
        expect400(post("validate", "{\"captureCapitalLiabilityInfo\":true,\"totalCapital\":\"abc\"}"));
    }
}
