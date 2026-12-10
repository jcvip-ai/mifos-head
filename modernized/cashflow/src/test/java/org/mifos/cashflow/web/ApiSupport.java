package org.mifos.cashflow.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.jayway.jsonpath.JsonPath;
import com.jayway.jsonpath.PathNotFoundException;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/** 測試共用工具（JSON 字串組裝與斷言），不含業務邏輯。 */
final class ApiSupport {
    static final String EXP = "CashFlowForm.monthlyCashFlows.expense";
    static final String REV = "CashFlowForm.monthlyCashFlows.revenue";
    static final String NOTES = "CashFlowForm.monthlyCashFlows.notes";
    static final String CUM = "cashFlowForm.cumulativeCashFlow.should.be.greater.than.zero";
    static final String CAPN = "cashFlowForm.totalCapital.should.not.be.empty";
    static final String CAP0 = "cashFlowForm.totalCapital.should.be.greater.than.zero";
    static final String LIABN = "cashFlowForm.totalLiability.should.not.be.empty";
    static final String LIABNEG = "cashFlowForm.totalLiability.should.be.non.negative";
    static final String IND = "cashFlowForm.indebtednessRatio.more.than.allowed";
    static final String BAD = "cashFlow.request.invalid";

    static final String MONTHS = "/api/cashflow/months";
    static final String BOUNDARIES = "/api/cashflow/boundaries";
    static final String BY_MONTHS = "/api/cashflow/forms/by-months";
    static final String BY_DUE = "/api/cashflow/forms/by-due-dates";
    static final String VALIDATE = "/api/cashflow/validate";
    static final String SAVE = "/api/cashflow";
    static final String REPAY = "/api/cashflow/repayment-capacity";
    static final String DISBURSE = "/api/cashflow/disbursement-adjustment";
    static final String LOAN_CF = "/api/cashflow/loan-account-cash-flow";

    private ApiSupport() {
    }

    static MvcResult call(MockMvc mvc, String path, String body) throws Exception {
        var req = org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post(path).contentType(MediaType.APPLICATION_JSON);
        if (body != null) {
            req = req.content(body);
        }
        return mvc.perform(req).andReturn();
    }

    static String post(MockMvc mvc, String path, String body, int status) throws Exception {
        MvcResult r = call(mvc, path, body);
        assertEquals(status, r.getResponse().getStatus(), r.getResponse().getContentAsString());
        return r.getResponse().getContentAsString();
    }

    static void bad(MockMvc mvc, String path, String body) throws Exception {
        String res = post(mvc, path, body, 400);
        errors(res, BAD);
    }

    /** 每個期望值形如 code|arg1|arg2（見 {@link #e}）。 */
    static void errors(String body, String... expected) {
        List<Map<String, Object>> list = JsonPath.read(body, "$.errors");
        assertEquals(expected.length, list.size(), body);
        for (int i = 0; i < expected.length; i++) {
            String[] parts = expected[i].split("\\|", -1);
            assertEquals(parts[0], list.get(i).get("code"), body);
            List<?> args = (List<?>) list.get(i).get("args");
            assertEquals(parts.length - 1, args.size(), body);
            for (int k = 1; k < parts.length; k++) {
                assertEquals(parts[k], args.get(k - 1), body);
            }
        }
    }

    static String e(String code, String... args) {
        return args.length == 0 ? code : code + "|" + String.join("|", args);
    }

    static String message(String body, int index) {
        return JsonPath.read(body, "$.errors[" + index + "].message");
    }

    static boolean absent(String body, String path) {
        try {
            JsonPath.read(body, path);
            return false;
        } catch (PathNotFoundException ex) {
            return true;
        }
    }

    static BigDecimal num(String body, String path) {
        Object v = JsonPath.read(body, path);
        return new BigDecimal(String.valueOf(v));
    }

    static void assertNum(String expected, String body, String path) {
        BigDecimal actual = num(body, path);
        assertTrue(new BigDecimal(expected).compareTo(actual) == 0, path + " expected " + expected + " but " + actual);
    }

    static int size(String body, String path) {
        return ((List<?>) JsonPath.read(body, path)).size();
    }

    static String str(String body, String path) {
        return JsonPath.read(body, path);
    }

    static void totals(String body, String expense, String revenue) {
        assertNum(expense, body, "$.totalExpenses");
        assertNum(revenue, body, "$.totalRevenues");
    }

    static void noTotals(String body) {
        assertTrue(absent(body, "$.totalExpenses") && absent(body, "$.totalRevenues"), body);
    }

    /** Java null＝不放該欄位；字串 "null"＝JSON null；其他為原樣 JSON 值。 */
    static String obj(String... kv) {
        StringBuilder sb = new StringBuilder("{");
        boolean first = true;
        for (int i = 0; i < kv.length; i += 2) {
            if (kv[i + 1] == null) {
                continue;
            }
            sb.append(first ? "" : ",").append('"').append(kv[i]).append("\":").append(kv[i + 1]);
            first = false;
        }
        return sb.append('}').toString();
    }

    /** 月份明細。month 例如 2012-01 → "2012-01-01"。 */
    static String m(String month, String revenue, String expense) {
        return mn(month, revenue, expense, null);
    }

    static String mn(String month, String revenue, String expense, String notes) {
        return obj("month", "\"" + month + "-01\"", "revenue", revenue, "expense", expense, "notes", notes);
    }

    static String list(String... items) {
        return "[" + String.join(",", items) + "]";
    }

    static String text(int length) {
        return "\"" + "x".repeat(length) + "\"";
    }

    /** OP4 請求：旗標、明細、總資本、總負債、loanAmount、indebtednessRatio。 */
    static String v(String flag, String months, String cap, String liab, String loan, String ratio) {
        return obj("captureCapitalLiabilityInfo", flag, "monthlyCashFlows", months, "totalCapital", cap,
                "totalLiability", liab, "loanAmount", loan, "indebtednessRatio", ratio);
    }
}
