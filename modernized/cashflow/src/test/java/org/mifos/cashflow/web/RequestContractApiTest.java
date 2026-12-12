package org.mifos.cashflow.web;

import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class RequestContractApiTest extends ApiTestSupport {

    private static final String P = "/api/cashflow/";
    private static final String GOOD = arr(m("2012-05", "1", "1"));
    private static final String NO_MONTH = arr("{\"revenue\":1,\"expense\":1}");

    private static Arguments c(String path, String body) {
        return Arguments.of(P + path, body);
    }

    private static String e1(String first, String last) {
        return obj("firstInstallmentDate", first, "lastInstallmentDate", last);
    }

    private static String e2(String year, String month, String n) {
        return obj("startYear", year, "startMonth", month, "numberOfMonths", n);
    }

    private static String e3(String flag, String month) {
        return obj("startYear", "2012", "startMonth", month, "noOfMonths", "3", "captureCapitalLiabilityInfo", flag);
    }

    private static String e4(String flag, String first) {
        return obj("firstInstallmentDate", first, "lastInstallmentDate", q("2012-02-01"),
                "captureCapitalLiabilityInfo", flag);
    }

    private static String e5(String flag, String months) {
        return obj("captureCapitalLiabilityInfo", flag, "monthlyCashFlows", months);
    }

    private static String e7(String disb, String months) {
        return obj("disbursementDate", disb, "loanAmount", "1000", "monthlyCashFlows", months);
    }

    static Stream<Arguments> cases() {
        return Stream.of(
                c("boundary", e1(q("2009-01-01"), ABSENT)),
                c("boundary", e1(q("2009-02-30"), q("2009-03-01"))),
                c("months", e2("2012", "1", q("abc"))),
                c("months", e2(ABSENT, "1", "3")),
                c("forms/prepare", e3(ABSENT, "1")),
                c("forms/prepare", e3("false", "13")),
                c("forms/retrieve", e4(ABSENT, q("2012-01-01"))),
                c("forms/retrieve", e4("false", ABSENT)),
                c("validate", e5(ABSENT, GOOD)),
                c("validate", e5("false", "[null]")),
                c("validate", e5("false", NO_MONTH)),
                c("monthly-details", e7(ABSENT, GOOD)),
                c("monthly-details", e7(q("2012-02-15"), "[null]")),
                c("monthly-details", e7(q("2012-02-15"), NO_MONTH)),
                c("loan-account-cash-flow", obj("monthlyCashFlows", "[null]")),
                c("loan-account-cash-flow", obj("monthlyCashFlows", NO_MONTH)),
                c("repayment-capacity", obj("totalRevenues", "1", "totalExpenses", "1", "loanAmount", "1")),
                c("repayment-capacity", obj("totalRevenues", "1", "totalExpenses", "1", "totalInstallmentAmount", "1")),
                c("total-balance", obj("totalRevenues", "1")),
                c("boundary", null),
                c("validate", null),
                c("repayment-capacity", null),
                c("save", "{"));
    }

    @ParameterizedTest(name = "#{index} {0}")
    @MethodSource("cases")
    @DisplayName("TC-CF-060 structural field errors -> 400")
    void structuralFields(String path, String body) throws Exception {
        expect400(post(path, body));
    }

    @Test
    @DisplayName("TC-CF-067 amount of wrong type -> 400")
    void amountWrongType() throws Exception {
        expect400(post(P + "validate", e5("false", arr("{\"month\":\"2012-05-01\",\"revenue\":\"abc\",\"expense\":5}"))));
        expect400(post(P + "validate", obj("captureCapitalLiabilityInfo", "true", "totalCapital", q("abc"),
                "monthlyCashFlows", GOOD)));
    }
}
