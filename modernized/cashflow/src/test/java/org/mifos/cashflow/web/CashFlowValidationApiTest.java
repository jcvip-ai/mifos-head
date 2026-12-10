package org.mifos.cashflow.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mifos.cashflow.web.ApiSupport.*;

import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CashFlowValidationApiTest {

    private static final String CAP0_TEXT = "Total Capital needs to be a value greater than zero.";
    private static final String CAPN_TEXT = "Please specify the total capital.";
    private static final String LIABN_TEXT = "Please specify the total liability.";
    private static final String LIABNEG_TEXT = "Total Liability needs to be non negative.";

    @Autowired
    private MockMvc mvc;

    private String ok(String body) throws Exception {
        return post(mvc, VALIDATE, body, 200);
    }

    private String invalid(String body, String... expected) throws Exception {
        String res = post(mvc, VALIDATE, body, 422);
        errors(res, expected);
        return res;
    }

    @Test
    @DisplayName("TC-CF-015 累計 ≤ 0 的月份各一則 CUM（May、July），無 June")
    @Tag("FR11") @Tag("FR5") @Tag("BR-CF-009") @Tag("BR-CF-004")
    void tc015() throws Exception {
        invalid(v("false", list(m("2012-05", "12", "13"), m("2012-06", "120", "12"), m("2012-07", "1", "108")),
                null, null, null, null), e(CUM, "May", "2012"), e(CUM, "July", "2012"));
    }

    @Test
    @DisplayName("TC-CF-016 月份缺值時不出 CUM，totals 為 null")
    @Tag("FR6") @Tag("BR-CF-009") @Tag("BR-CF-015")
    void tc016() throws Exception {
        String res = invalid(v("false", list(m("2012-05", "12", "13"), m("2012-06", "null", "null")),
                null, null, null, null), e(EXP, "June", "2012"), e(REV, "June", "2012"));
        noTotals(res);
    }

    @Test
    @DisplayName("TC-CF-017 兩筆明細各自處理：CUM(January)、CUM(February)")
    @Tag("FR6.1") @Tag("BR-CF-022")
    void tc017() throws Exception {
        invalid(v("false", list(m("2012-01", "12", "12"), m("2012-02", "23", "34")), null, null, null, null),
                e(CUM, "January", "2012"), e(CUM, "February", "2012"));
    }

    @ParameterizedTest(name = "case {0}")
    @ValueSource(strings = {"a", "b", "c", "d"})
    @DisplayName("TC-CF-018 缺支出／缺收入與英文月名")
    @Tag("FR7") @Tag("FR8") @Tag("FR10") @Tag("BR-CF-006") @Tag("BR-CF-007") @Tag("BR-CF-023")
    void tc018(String c) throws Exception {
        String body = switch (c) {
            case "a" -> v("false", list(m("2012-01", "10", "null")), null, null, null, null);
            case "b" -> v("false", list(m("2012-03", null, "5")), null, null, null, null);
            case "c" -> v("false", list(m("2012-03", "null", "5")), null, null, null, null);
            default -> v("false", list(m("2012-09", "7", "null")), null, null, null, null);
        };
        var result = mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post(VALIDATE).contentType(MediaType.APPLICATION_JSON).content(body)
                .header("Accept-Language", c.equals("d") ? "zh-TW" : "en")).andReturn().getResponse();
        assertEquals(422, result.getStatus());
        String res = result.getContentAsString();
        switch (c) {
            case "a" -> {
                errors(res, e(EXP, "January", "2012"));
                assertEquals("Please specify expense for January 2012.", message(res, 0));
            }
            case "b", "c" -> {
                errors(res, e(REV, "March", "2012"));
                assertEquals("Please specify revenue for March 2012.", message(res, 0));
            }
            default -> errors(res, e(EXP, "September", "2012"));
        }
        noTotals(res);
    }

    @Test
    @DisplayName("TC-CF-019 一個月跑完才換下一月；無 CUM")
    @Tag("FR6") @Tag("BR-CF-005")
    void tc019() throws Exception {
        invalid(v("false", list(mn("2012-01", "null", "null", text(301)), m("2012-02", "null", "5")),
                null, null, null, null), e(EXP, "January", "2012"), e(REV, "January", "2012"),
                e(NOTES, "January", "2012"), e(REV, "February", "2012"));
    }

    @ParameterizedTest(name = "case {0}")
    @ValueSource(strings = {"a", "b", "c", "d"})
    @DisplayName("TC-CF-020 備註長度 300／301／null／空字串")
    @Tag("FR9") @Tag("BR-CF-008")
    void tc020(String c) throws Exception {
        String notes = switch (c) {
            case "a" -> text(300);
            case "b" -> text(301);
            case "c" -> "null";
            default -> "\"\"";
        };
        String body = v("false", list(mn("2012-02", "10", "5", notes)), null, null, null, null);
        if (c.equals("b")) {
            String res = invalid(body, e(NOTES, "February", "2012"));
            assertEquals("Notes should be less than 300 characters for February 2012.", message(res, 0));
        } else {
            totals(ok(body), "5", "10");
        }
    }

    @ParameterizedTest(name = "case {0}")
    @ValueSource(strings = {"a", "b"})
    @DisplayName("TC-CF-021 ②略過，③④照跑")
    @Tag("FR6") @Tag("BR-CF-005")
    void tc021(String c) throws Exception {
        if (c.equals("a")) {
            noTotals(invalid(v("true", list(m("2012-01", "10", "null")), null, "5", null, null),
                    e(EXP, "January", "2012"), e(CAPN)));
        } else {
            invalid(v("true", list(m("2012-01", "10", "null")), "100", "5", "1000", "1000"),
                    e(EXP, "January", "2012"), e(IND, "1005.0", "1000.0"));
        }
    }

    @ParameterizedTest(name = "case {0}")
    @ValueSource(strings = {"a", "b", "c"})
    @DisplayName("TC-CF-022 明細缺席或 null 時資本與負債視為 0")
    @Tag("FR6.1") @Tag("FR12.3") @Tag("BR-CF-022") @Tag("BR-CF-021")
    void tc022(String c) throws Exception {
        switch (c) {
            case "a" -> totals(ok(v("false", null, null, null, null, null)), "0", "0");
            case "b" -> invalid(v("true", null, null, null, null, null), e(CAP0));
            default -> invalid(v("true", "null", null, null, null, null), e(CAP0));
        }
    }

    @ParameterizedTest(name = "case {0}")
    @ValueSource(strings = {"a", "b", "c"})
    @DisplayName("TC-CF-023 空清單不略過資本檢查")
    @Tag("FR6.1") @Tag("BR-CF-022")
    void tc023(String c) throws Exception {
        switch (c) {
            case "a" -> invalid(v("true", "[]", null, "5", null, null), e(CAPN));
            case "b" -> invalid(v("true", "[]", "0", "5", null, null), e(CAP0));
            default -> totals(ok(v("false", "[]", null, null, null, null)), "0", "0");
        }
    }

    @Test
    @DisplayName("TC-CF-024 OP4[true;[];123;456;null;0] → 200，tot(0,0)")
    @Tag("FR12.1") @Tag("FR12.2") @Tag("FR13") @Tag("BR-CF-010") @Tag("BR-CF-011") @Tag("BR-CF-012") @Tag("BR-CF-013")
    void tc024() throws Exception {
        String res = ok(v("true", "[]", "123", "456", null, "0"));
        assertTrue(absent(res, "$.errors"));
        totals(res, "0", "0");
    }

    @Test
    @DisplayName("TC-CF-025 旗標 false 不驗資本與負債 → 200")
    @Tag("FR12") @Tag("BR-CF-010")
    void tc025() throws Exception {
        assertTrue(absent(ok(v("false", "[]", null, null, null, "0")), "$.errors"));
    }

    @Test
    @DisplayName("TC-CF-026 OP4[true;[];0;0;null;null] → E=[CAP0]")
    @Tag("FR12.1") @Tag("BR-CF-011")
    void tc026() throws Exception {
        String res = invalid(v("true", "[]", "0", "0", null, null), e(CAP0));
        assertEquals(CAP0_TEXT, message(res, 0));
    }

    @ParameterizedTest(name = "case {0}")
    @ValueSource(strings = {"a", "b"})
    @DisplayName("TC-CF-027 總資本與總負債皆 null／缺席 → E=[CAPN,LIABN]")
    @Tag("FR12.1") @Tag("FR12.2") @Tag("FR20") @Tag("BR-CF-011") @Tag("BR-CF-012")
    void tc027(String c) throws Exception {
        String body = c.equals("a") ? v("true", "[]", "null", "null", null, null) : v("true", "[]", null, null, null, null);
        String res = invalid(body, e(CAPN), e(LIABN));
        assertEquals(CAPN_TEXT, message(res, 0));
        assertEquals(LIABN_TEXT, message(res, 1));
    }

    @Test
    @DisplayName("TC-CF-028 OP4[true;[];-23;-1;null;null] → E=[CAP0,LIABNEG]")
    @Tag("FR12.1") @Tag("FR12.2") @Tag("BR-CF-011") @Tag("BR-CF-012")
    void tc028() throws Exception {
        String res = invalid(v("true", "[]", "-23", "-1", null, null), e(CAP0), e(LIABNEG));
        assertEquals(CAP0_TEXT, message(res, 0));
        assertEquals(LIABNEG_TEXT, message(res, 1));
    }

    @Test
    @DisplayName("TC-CF-029 OP4[true;[];100;5;1000;1000] → E=[IND(1005.0,1000.0)]")
    @Tag("FR13.1") @Tag("BR-CF-014")
    void tc029() throws Exception {
        invalid(v("true", "[]", "100", "5", "1000", "1000"), e(IND, "1005.0", "1000.0"));
    }

    @Test
    @DisplayName("TC-CF-030 OP4[true;[];33;5;1000;1000] → 422，E=[IND(3045.45,1000.0)]")
    @Tag("FR13.1") @Tag("BR-CF-014")
    void tc030() throws Exception {
        invalid(v("true", "[]", "33", "5", "1000", "1000"), e(IND, "3045.45", "1000.0"));
    }

    @Test
    @DisplayName("TC-CF-031 OP4[true;[];1000;5;1000;1000] → 200")
    @Tag("FR13.1") @Tag("BR-CF-014")
    void tc031() throws Exception {
        assertTrue(absent(ok(v("true", "[]", "1000", "5", "1000", "1000")), "$.errors"));
    }

    @ParameterizedTest(name = "case {0}")
    @ValueSource(strings = {"a", "b", "c", "d", "e", "f"})
    @DisplayName("TC-CF-032 負債比驗證的啟動條件")
    @Tag("FR13") @Tag("FR12.3") @Tag("BR-CF-013") @Tag("BR-CF-021")
    void tc032(String c) throws Exception {
        switch (c) {
            case "a" -> assertTrue(absent(ok(v("true", "[]", "10", "10", "123", "null")), "$.errors"));
            case "b" -> assertTrue(absent(ok(v("true", "[]", "10", "10", "123", "0")), "$.errors"));
            case "c" -> assertTrue(absent(ok(v("true", "[]", "10", "10", "null", "123")), "$.errors"));
            case "d" -> invalid(v("true", null, null, null, "123", "123"), e(CAP0));
            case "e" -> assertTrue(absent(ok(v("false", "[]", "10", "10", "123", "123")), "$.errors"));
            default -> invalid(v("true", "[]", "10", "10", "123", "123"), e(IND, "1330.0", "123.0"));
        }
    }

    @ParameterizedTest(name = "case {0}")
    @ValueSource(strings = {"a", "b", "c", "d"})
    @DisplayName("TC-CF-033 負債 0 合法、相等也出錯、HALF_EVEN")
    @Tag("FR12.2") @Tag("FR13.1") @Tag("BR-CF-012") @Tag("BR-CF-014")
    void tc033(String c) throws Exception {
        switch (c) {
            case "a" -> assertTrue(absent(ok(v("true", "[]", "100", "0", null, null)), "$.errors"));
            case "b" -> invalid(v("true", "[]", "100", "0", "1000", "1000"), e(IND, "1000.0", "1000.0"));
            case "c" -> assertTrue(absent(ok(v("true", "[]", "100", "0", "1000", "1000.01")), "$.errors"));
            default -> invalid(v("true", "[]", "160", "0", "1", "0.62"), e(IND, "0.62", "0.62"));
        }
    }

    @Test
    @DisplayName("TC-CF-035 OP4[false;[M(01;100,40),M(02;30,20)]] → 200，tot(60,130)")
    @Tag("FR14") @Tag("BR-CF-015")
    void tc035() throws Exception {
        totals(ok(v("false", list(m("2012-01", "100", "40"), m("2012-02", "30", "20")), null, null, null, null)),
                "60", "130");
    }

    @Test
    @DisplayName("TC-CF-056 明細缺席時請求帶的 totalCapital 不採用 → E=[CAP0]")
    @Tag("BR3.4") @Tag("BR2.4")
    void tc056() throws Exception {
        String res = invalid(v("true", null, "100", "null", null, null), e(CAP0));
        assertEquals(CAP0_TEXT, message(res, 0));
    }

    @ParameterizedTest(name = "case {0}")
    @ValueSource(strings = {"a", "b"})
    @DisplayName("TC-CF-057 ③或④有錯誤時不回傳 totals")
    @Tag("BR2.3") @Tag("BR4.1")
    void tc057(String c) throws Exception {
        String months = list(m("2012-01", "100", "40"));
        if (c.equals("a")) {
            noTotals(invalid(v("true", months, "100", "5", "1000", "1000"), e(IND, "1005.0", "1000.0")));
        } else {
            String res = invalid(v("true", months, "0", "5", "null", "null"), e(CAP0));
            noTotals(res);
            assertEquals(CAP0_TEXT, message(res, 0));
        }
    }

    static Stream<Arguments> table1() {
        String none = null;
        String[] rows = {"ABSENT", "[]", "[null]", "[{\"revenue\":1,\"expense\":1}]"};
        String[] caps = {none, "null", "0", "100"};
        String[][] expected = {
            {"CAP0", "CAP0", "CAP0", "CAP0"},
            {"CAPN", "CAPN", "CAP0", "OK"},
            {"BAD", "BAD", "BAD", "BAD"},
            {"BAD", "BAD", "BAD", "BAD"}};
        Stream.Builder<Arguments> b = Stream.builder();
        for (int r = 0; r < 4; r++) {
            for (int k = 0; k < 4; k++) {
                b.add(Arguments.of(rows[r], caps[k], expected[r][k]));
            }
        }
        return b.build();
    }

    @ParameterizedTest(name = "months={0} cap={1} → {2}")
    @MethodSource("table1")
    @DisplayName("TC-CF-060 OP4 明細狀態 × totalCapital 共 16 格")
    @Tag("BR2.4") @Tag("BR3.2") @Tag("BR3.4") @Tag("BR6.3")
    void tc060(String months, String cap, String expect) throws Exception {
        String body = v("true", months.equals("ABSENT") ? null : months, cap, "5", null, null);
        switch (expect) {
            case "BAD" -> bad(mvc, VALIDATE, body);
            case "OK" -> totals(ok(body), "0", "0");
            case "CAPN" -> assertEquals(CAPN_TEXT, message(invalid(body, e(CAPN)), 0));
            default -> assertEquals(CAP0_TEXT, message(invalid(body, e(CAP0)), 0));
        }
    }
}
