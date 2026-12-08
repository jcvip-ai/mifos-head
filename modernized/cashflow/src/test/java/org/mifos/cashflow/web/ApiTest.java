package org.mifos.cashflow.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.TimeZone;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/** OP1～OP4（期間、月表、建表單）與其請求邊界。 */
class ApiTest extends ApiTestBase {

    private JsonNode boundaries(String first, String last) throws Exception {
        MvcResult r = post(BASE + "/boundaries",
                "{\"firstDueDate\":\"" + first + "\",\"lastDueDate\":\"" + last + "\"}");
        assertThat(status(r)).isEqualTo(200);
        return body(r);
    }

    private void assertBoundary(JsonNode b, int month, int year, int n) {
        assertThat(b.get("startMonth").asInt()).isEqualTo(month);
        assertThat(b.get("startYear").asInt()).isEqualTo(year);
        assertThat(b.get("numberOfMonths").asInt()).isEqualTo(n);
    }

    @Test
    @DisplayName("TC-CF-001 同一天的首末期到期日")
    void tc001() throws Exception {
        assertBoundary(boundaries("2009-12-31", "2009-12-31"), 11, 2009, 3);
    }

    @Test
    @DisplayName("TC-CF-002 月初與月底")
    void tc002() throws Exception {
        assertBoundary(boundaries("2009-12-01", "2009-12-31"), 11, 2009, 3);
    }

    @Test
    @DisplayName("TC-CF-003 跨年")
    void tc003() throws Exception {
        assertBoundary(boundaries("2009-12-01", "2010-01-01"), 11, 2009, 4);
    }

    @Test
    @DisplayName("TC-CF-004 跨年且月初對月底")
    void tc004() throws Exception {
        assertBoundary(boundaries("2009-12-01", "2010-01-31"), 11, 2009, 4);
    }

    @Test
    @DisplayName("TC-CF-005 月中日期")
    void tc005() throws Exception {
        assertBoundary(boundaries("2009-12-31", "2010-01-07"), 11, 2009, 4);
    }

    @Test
    @DisplayName("TC-CF-006 預設時區不影響邊界")
    void tc006() throws Exception {
        TimeZone original = TimeZone.getDefault();
        try {
            for (String zone : new String[] {"UTC", "Asia/Taipei"}) {
                TimeZone.setDefault(TimeZone.getTimeZone(zone));
                assertBoundary(boundaries("2009-12-31", "2010-01-07"), 11, 2009, 4);
            }
        } finally {
            TimeZone.setDefault(original);
        }
    }

    @Test
    @DisplayName("TC-CF-008 OP2 月份為純日期字串")
    void tc008() throws Exception {
        MvcResult r = post(BASE + "/months", "{\"startYear\":2012,\"startMonth\":12,\"numberOfMonths\":3}");
        assertThat(status(r)).isEqualTo(200);
        JsonNode list = body(r).get("monthlyCashFlows");
        assertThat(list.size()).isEqualTo(3);
        assertThat(list.get(0).get("month").asString()).isEqualTo("2012-12-01");
        assertThat(list.get(1).get("month").asString()).isEqualTo("2013-01-01");
        assertThat(list.get(2).get("month").asString()).isEqualTo("2013-02-01");
    }

    @Test
    @DisplayName("TC-CF-011 OP4 依年月月數建表單")
    void tc011() throws Exception {
        MvcResult r = post(BASE + "/forms/by-period", "{\"startYear\":2012,\"startMonth\":1,\"noOfMonths\":12,"
                + "\"loanAmount\":1234,\"indebtednessRatio\":12.0,\"captureCapitalLiabilityInfo\":true}");
        assertThat(status(r)).isEqualTo(200);
        JsonNode b = body(r);
        assertThat(b.get("monthlyCashFlows").size()).isEqualTo(12);
        assertThat(b.at("/monthlyCashFlows/0/month").asString()).isEqualTo("2012-01-01");
        assertThat(b.at("/monthlyCashFlows/11/month").asString()).isEqualTo("2012-12-01");
        assertThat(dec(b, "/loanAmount")).isEqualByComparingTo("1234");
        assertThat(dec(b, "/indebtednessRatio")).isEqualByComparingTo("12.0");
        assertThat(b.get("captureCapitalLiabilityInfo").asBoolean()).isTrue();
    }

    @Test
    @DisplayName("TC-CF-012 OP3 依到期日建表單")
    void tc012() throws Exception {
        MvcResult r = post(BASE + "/forms/by-due-dates", "{\"firstDueDate\":\"2009-12-01\",\"lastDueDate\":\"2010-01-31\","
                + "\"captureCapitalLiabilityInfo\":true,\"loanAmount\":1000,\"indebtednessRatio\":12.5}");
        assertThat(status(r)).isEqualTo(200);
        JsonNode b = body(r);
        String[] expected = {"2009-11-01", "2009-12-01", "2010-01-01", "2010-02-01"};
        assertThat(b.get("monthlyCashFlows").size()).isEqualTo(4);
        for (int i = 0; i < 4; i++) {
            JsonNode m = b.at("/monthlyCashFlows/" + i);
            assertThat(m.get("month").asString()).isEqualTo(expected[i]);
            assertThat(m.get("revenue") == null || m.get("revenue").isNull()).isTrue();
            assertThat(m.get("expense") == null || m.get("expense").isNull()).isTrue();
        }
        assertThat(b.get("captureCapitalLiabilityInfo").asBoolean()).isTrue();
        assertThat(dec(b, "/loanAmount")).isEqualByComparingTo(new BigDecimal("1000"));
        assertThat(dec(b, "/indebtednessRatio")).isEqualByComparingTo(new BigDecimal("12.5"));
    }

    private void assertBadRequest(String path, String content) throws Exception {
        MvcResult r = post(BASE + path, content);
        assertThat(status(r)).isEqualTo(400);
        assertThat(body(r).get("error").asString()).isEqualTo("BAD_REQUEST");
    }

    @ParameterizedTest(name = "[{index}] {0}")
    @DisplayName("TC-CF-055 OP1 請求不合法")
    @ValueSource(strings = {"{\"firstDueDate\":\"2009-12-31\"}", "not json",
        "{\"firstDueDate\":\"2009-12-31T10:00:00\",\"lastDueDate\":\"2009-12-31\"}",
        "{\"firstDueDate\":\"2009-13-45\",\"lastDueDate\":\"2009-12-31\"}"})
    void tc055(String content) throws Exception {
        assertBadRequest("/boundaries", content);
    }

    @ParameterizedTest(name = "[{index}] {0}")
    @DisplayName("TC-CF-056 OP2 請求不合法")
    @ValueSource(strings = {"{\"startYear\":2012,\"startMonth\":12}", "not json"})
    void tc056(String content) throws Exception {
        assertBadRequest("/months", content);
    }

    @ParameterizedTest(name = "[{index}] {0}")
    @DisplayName("TC-CF-057 OP3 請求不合法")
    @ValueSource(strings = {"{\"firstDueDate\":\"2009-12-01\"}", "not json",
        "{\"firstDueDate\":\"2009-12-01T00:00:00\",\"lastDueDate\":\"2010-01-31\"}"})
    void tc057(String content) throws Exception {
        assertBadRequest("/forms/by-due-dates", content);
    }

    @ParameterizedTest(name = "[{index}] {0}")
    @DisplayName("TC-CF-058 OP4 請求不合法")
    @ValueSource(strings = {"{\"startYear\":2012,\"startMonth\":1}", "not json"})
    void tc058(String content) throws Exception {
        assertBadRequest("/forms/by-period", content);
    }

    @Test
    @DisplayName("TC-CF-070 月數超過上限（OP1）回 400")
    void tc070() throws Exception {
        assertBadRequest("/boundaries", "{\"firstDueDate\":\"2000-01-01\",\"lastDueDate\":\"2100-01-01\"}");
    }

    @Test
    @DisplayName("TC-CF-071 月數上限 600（OP2、OP4）")
    void tc071() throws Exception {
        assertBadRequest("/months", "{\"startYear\":2012,\"startMonth\":1,\"numberOfMonths\":601}");
        assertBadRequest("/forms/by-period", "{\"startYear\":2012,\"startMonth\":1,\"noOfMonths\":601}");
        MvcResult r = post(BASE + "/months", "{\"startYear\":2012,\"startMonth\":1,\"numberOfMonths\":600}");
        assertThat(status(r)).isEqualTo(200);
        assertThat(body(r).get("monthlyCashFlows").size()).isEqualTo(600);
    }

    @Test
    @DisplayName("TC-CF-072 起始月需為 1～12")
    void tc072() throws Exception {
        for (int m : new int[] {0, 13}) {
            assertBadRequest("/months", "{\"startYear\":2012,\"startMonth\":" + m + ",\"numberOfMonths\":3}");
            assertBadRequest("/forms/by-period", "{\"startYear\":2012,\"startMonth\":" + m + ",\"noOfMonths\":3}");
        }
    }
}
