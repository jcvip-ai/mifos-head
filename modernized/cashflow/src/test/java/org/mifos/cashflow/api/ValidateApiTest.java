package org.mifos.cashflow.api;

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
class ValidateApiTest extends ApiTestBase {

    private static final String MAY = "2012-05-01";

    ResultActions v(String body) throws Exception {
        return post("/cashflow/validate", body);
    }

    ResultActions ok(String body) throws Exception {
        return v(body).andExpect(status().isOk()).andExpect(jsonPath("$.errors").doesNotExist());
    }

    /** 422 with exactly the given codes, in order. */
    ResultActions bad(String body, String... expected) throws Exception {
        ResultActions r = v(body).andExpect(status().isUnprocessableEntity());
        assertEquals(List.of(expected), codes(r));
        return r;
    }

    /** body with a single month 2012-12 r10/e0 and the given notes. */
    static String withNotes(String notes) {
        return val(null, null, null, det(null, null, mn("2012-12-01", 10, 0, notes)));
    }

    /** capture true detail with no months. */
    static String cap(Object capital, Object liability, Object loan, Object ratio) {
        return val(true, loan, ratio, det(capital, liability));
    }

    @Test @DisplayName("TC-CF-015 validate without cash flow detail")
    void tc015() throws Exception {
        bad(val(true, null, null, null), CAP0);
        v(val(false, null, null, null)).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalRevenues").value(0)).andExpect(jsonPath("$.totalExpenses").value(0));
    }

    @Test @DisplayName("TC-CF-024 expense required, zero and negative allowed")
    void tc024() throws Exception {
        ResultActions r = bad(val(null, null, null, det(null, null, m("2012-12-01", 10, null))), E);
        assertEquals(List.of("December"), firstArgs(r));
        assertEquals(List.of("2012"), secondArgs(r));
        ok(val(null, null, null, det(null, null, m("2012-12-01", 10, 0))));
        ok(val(null, null, null, det(null, null, m("2012-12-01", 10, -1))));
    }

    @Test @DisplayName("TC-CF-025 revenue required")
    void tc025() throws Exception {
        ResultActions r = bad(val(null, null, null, det(null, null, m("2013-01-01", null, 5))), R);
        assertEquals(List.of("January"), firstArgs(r));
        assertEquals(List.of("2013"), secondArgs(r));
        ok(val(null, null, null, det(null, null, m("2012-12-01", 10, 0), m("2013-01-01", 0, 0))));
    }

    @Test @DisplayName("TC-CF-026 notes of 300 characters, null and empty are valid")
    void tc026() throws Exception {
        ok(withNotes("x".repeat(300)));
        ok(withNotes(null));
        ok(withNotes(""));
    }

    @Test @DisplayName("TC-CF-027 notes of 301 characters rejected")
    void tc027() throws Exception {
        ResultActions r = bad(withNotes("x".repeat(301)), N);
        assertEquals(List.of("December"), firstArgs(r));
        assertEquals(List.of("2012"), secondArgs(r));
    }

    @Test @DisplayName("TC-CF-028 expense, revenue and notes are all reported")
    void tc028() throws Exception {
        ResultActions r = bad(val(null, null, null, det(null, null, mn(MAY, null, null, "y".repeat(301)))), E, R, N);
        assertEquals(List.of("May", "May", "May"), firstArgs(r));
        assertEquals(List.of("2012", "2012", "2012"), secondArgs(r));
    }

    @Test @DisplayName("TC-CF-029 cumulative cash flow must be greater than zero")
    void tc029() throws Exception {
        ResultActions r = bad(val(null, null, null, det(null, null,
                m(MAY, 12, 13), m("2012-06-01", 120, 12), m("2012-07-01", 1, 108))), CUM, CUM);
        assertEquals(List.of("May", "July"), firstArgs(r));
    }

    @Test @DisplayName("TC-CF-030 cumulative check skipped when other errors exist")
    void tc030() throws Exception {
        bad(val(null, null, null, det(null, null, m(MAY, 10, null), m("2012-06-01", 1, 5))), E);
    }

    @Test @DisplayName("TC-CF-031 cumulative ignores list order and counts equal dates")
    void tc031() throws Exception {
        ResultActions r = bad(val(null, null, null, det(null, null,
                m("2012-07-01", 1, 108), m(MAY, 12, 13), m("2012-06-01", 120, 12))), CUM, CUM);
        assertEquals(List.of("July", "May"), firstArgs(r));
        bad(val(null, null, null, det(null, null, m(MAY, 10, 0), m(MAY, 0, 20))), CUM, CUM);
    }

    @Test @DisplayName("TC-CF-032 capture with valid capital and liability")
    void tc032() throws Exception { ok(cap(123, 456, null, 0)); }

    @Test @DisplayName("TC-CF-033 no capital checks when capture is false")
    void tc033() throws Exception { ok(val(false, null, null, det(null, null))); }

    @Test @DisplayName("TC-CF-034 capital zero rejected")
    void tc034() throws Exception {
        assertTrue(codes(v(cap(0, 0, null, null)).andExpect(status().isUnprocessableEntity())).contains(CAP0));
    }

    @Test @DisplayName("TC-CF-035 null capital and liability")
    void tc035() throws Exception {
        List<String> c = codes(v(cap(null, null, null, null)).andExpect(status().isUnprocessableEntity()));
        assertTrue(c.contains(CAPE) && c.contains(LIABE));
        assertFalse(c.contains(CAP0));
    }

    @Test @DisplayName("TC-CF-036 negative capital and liability")
    void tc036() throws Exception {
        List<String> c = codes(v(cap(-23, -1, null, null)).andExpect(status().isUnprocessableEntity()));
        assertTrue(c.contains(CAP0) && c.contains(LIABN));
    }

    @Test @DisplayName("TC-CF-037 liability zero is valid")
    void tc037() throws Exception {
        ok(cap(100, 0, null, 0));
        bad(cap(0, 0, null, 0), CAP0);
    }

    private String base(Object capture, Object loan, Object ratio, String detail) {
        return val(capture, loan, ratio, detail);
    }

    private String baseDetail() { return det(10, 10); }

    @Test @DisplayName("TC-CF-038 ratio null skips indebtedness check")
    void tc038() throws Exception { ok(base(true, 123, null, baseDetail())); }

    @Test @DisplayName("TC-CF-039 ratio zero skips indebtedness check")
    void tc039() throws Exception { ok(base(true, 123, 0, baseDetail())); }

    @Test @DisplayName("TC-CF-040 loan null skips indebtedness check")
    void tc040() throws Exception { ok(base(true, null, 123, baseDetail())); }

    @Test @DisplayName("TC-CF-041 no detail only reports capital")
    void tc041() throws Exception { bad(base(true, 123, 123, null), CAP0); }

    @Test @DisplayName("TC-CF-042 capture false skips indebtedness check")
    void tc042() throws Exception { ok(base(false, 123, 123, baseDetail())); }

    @Test @DisplayName("TC-CF-043 indebtedness ratio exceeded")
    void tc043() throws Exception {
        bad(base(true, 123, 123, baseDetail()), RATIO)
                .andExpect(jsonPath("$.errors[0].args[0]").value(1330.0))
                .andExpect(jsonPath("$.errors[0].args[1]").value(123.0));
    }

    @Test @DisplayName("TC-CF-044 missing capital or liability skips indebtedness check")
    void tc044() throws Exception {
        bad(cap(null, 5, 100, 10), CAPE);
        bad(cap(0, 5, 100, 10), CAP0);
        bad(cap(100, null, 100, 10), LIABE);
    }

    @Test @DisplayName("TC-CF-045 calculated ratio above allowed")
    void tc045() throws Exception {
        bad(cap(100, 5, 1000, 1000), RATIO)
                .andExpect(jsonPath("$.errors[0].args[0]").value(1005.0))
                .andExpect(jsonPath("$.errors[0].args[1]").value(1000.0));
    }

    @Test @DisplayName("TC-CF-046 non terminating division does not fail")
    void tc046() throws Exception {
        bad(cap(33, 5, 1000, 1000), RATIO)
                .andExpect(jsonPath("$.errors[0].args[0]").value(3045.45))
                .andExpect(jsonPath("$.errors[0].args[1]").value(1000.0));
    }

    @Test @DisplayName("TC-CF-047 calculated ratio below allowed")
    void tc047() throws Exception { ok(cap(1000, 5, 1000, 1000)); }

    @Test @DisplayName("TC-CF-048 calculated ratio equal to allowed is an error")
    void tc048() throws Exception {
        bad(cap(100, 5, 95, 100), RATIO)
                .andExpect(jsonPath("$.errors[0].args[0]").value(100.0))
                .andExpect(jsonPath("$.errors[0].args[1]").value(100.0));
        ok(cap(100, 5, 95, 100.01));
    }

    @Test @DisplayName("TC-CF-049 ratio rounded HALF_EVEN")
    void tc049() throws Exception {
        bad(cap(32, 0, 1, 3), RATIO)
                .andExpect(jsonPath("$.errors[0].args[0]").value(3.12))
                .andExpect(jsonPath("$.errors[0].args[1]").value(3.0));
    }

    @Test @DisplayName("TC-CF-050 totals of revenues and expenses")
    void tc050() throws Exception {
        ok(val(null, null, null, det(null, null,
                m(MAY, 50, 20), m("2012-06-01", 30, 26), m("2012-07-01", 20, 30))))
                .andExpect(jsonPath("$.totalRevenues").value(100))
                .andExpect(jsonPath("$.totalExpenses").value(76));
    }

    @Test @DisplayName("TC-CF-051 monthly and capital errors suppress cumulative and totals")
    void tc051() throws Exception {
        ResultActions r = bad(val(true, null, null, det(null, 0, m("2012-01-01", 10, null))), E, CAPE);
        r.andExpect(jsonPath("$.totalRevenues").doesNotExist()).andExpect(jsonPath("$.totalExpenses").doesNotExist());
        assertEquals(List.of("January"), firstArgs(r).subList(0, 1));
        assertEquals(List.of("2012"), secondArgs(r).subList(0, 1));
    }

    @Test @DisplayName("TC-CF-052 indebtedness error is not protected and removes totals")
    void tc052() throws Exception {
        bad(val(true, 1000, 1000, det(100, 5, m(MAY, 50, 20))), RATIO)
                .andExpect(jsonPath("$.totalRevenues").doesNotExist())
                .andExpect(jsonPath("$.totalExpenses").doesNotExist());
    }
}
