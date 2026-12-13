package org.mifos.cashflow.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.ResultMatcher;

/** 測試輔助：組 JSON 與共用斷言（C9 圖例的縮寫）。 */
final class TestJson {
    static final String X = "CashFlowForm.monthlyCashFlows.expense";
    static final String R = "CashFlowForm.monthlyCashFlows.revenue";
    static final String N = "CashFlowForm.monthlyCashFlows.notes";
    static final String CUM = "cashFlowForm.cumulativeCashFlow.should.be.greater.than.zero";
    static final String CAPE = "cashFlowForm.totalCapital.should.not.be.empty";
    static final String CAP0 = "cashFlowForm.totalCapital.should.be.greater.than.zero";
    static final String LIABE = "cashFlowForm.totalLiability.should.not.be.empty";
    static final String LIABN = "cashFlowForm.totalLiability.should.be.non.negative";
    static final String IND = "cashFlowForm.indebtednessRatio.more.than.allowed";

    private TestJson() {
    }

    static String rep(String s, int n) {
        return s.repeat(n);
    }

    /** M(yyyy-MM, 收入, 支出[, 備註])：該月 1 日；null 字串＝JSON null。 */
    static String m(String ym, String revenue, String expense) {
        return m(ym, revenue, expense, null);
    }

    static String m(String ym, String revenue, String expense, String notes) {
        return "{\"month\":\"" + ym + "-01\",\"revenue\":" + revenue + ",\"expense\":" + expense
                + ",\"notes\":" + (notes == null ? "null" : "\"" + notes + "\"") + "}";
    }

    static String arr(String... items) {
        return "[" + String.join(",", items) + "]";
    }

    /** E5 / E8 的 Form 本體；months 為 null 表示 key 缺席。 */
    static String form(String flag, String cap, String liab, String loan, String ratio, String months) {
        return "{\"captureCapitalLiabilityInfo\":" + flag + ",\"totalCapital\":" + cap + ",\"totalLiability\":" + liab
                + ",\"loanAmount\":" + loan + ",\"indebtednessRatio\":" + ratio
                + (months == null ? "" : ",\"monthlyCashFlows\":" + months) + "}";
    }

    static String[] err(String code, String... args) {
        String[] r = new String[args.length + 1];
        r[0] = code;
        System.arraycopy(args, 0, r, 1, args.length);
        return r;
    }

    /** 422：valid=false，errors 依序且恰為這些項目（code 與 args），totals=null。 */
    static void expect422(ResultActions r, String[]... errors) throws Exception {
        r.andExpect(status().is(422)).andExpect(jsonPath("$.valid").value(false))
                .andExpect(isNull("$.totals"))
                .andExpect(jsonPath("$.errors.length()").value(errors.length));
        for (int i = 0; i < errors.length; i++) {
            r.andExpect(jsonPath("$.errors[" + i + "].code").value(errors[i][0]));
            List<String> args = List.of(errors[i]).subList(1, errors[i].length);
            r.andExpect(jsonPath("$.errors[" + i + "].args.length()").value(args.size()));
            for (int a = 0; a < args.size(); a++) {
                r.andExpect(jsonPath("$.errors[" + i + "].args[" + a + "]").value(args.get(a)));
            }
        }
    }

    /** 200：valid=true、errors=[]。 */
    static ResultActions expectOk(ResultActions r) throws Exception {
        return r.andExpect(status().isOk()).andExpect(jsonPath("$.valid").value(true))
                .andExpect(jsonPath("$.errors.length()").value(0));
    }

    static void expect400(ResultActions r) throws Exception {
        r.andExpect(status().isBadRequest()).andExpect(jsonPath("$.valid").value(false))
                .andExpect(jsonPath("$.errors.length()").value(1))
                .andExpect(jsonPath("$.errors[0].code").value("cashFlow.request.invalid"))
                .andExpect(jsonPath("$.errors[0].args.length()").value(0))
                .andExpect(isNull("$.totals"));
    }

    /** 數值比較（compareTo），不比字串。 */
    static ResultMatcher dec(String path, String expected) {
        return result -> {
            Object v = JsonPath.read(result.getResponse().getContentAsString(), path);
            assertThat(v).as(path).isNotNull();
            assertThat(new BigDecimal(v.toString())).as(path).isEqualByComparingTo(new BigDecimal(expected));
        };
    }

    static ResultMatcher isNull(String path) {
        return jsonPath(path).value(org.hamcrest.Matchers.nullValue());
    }
}
