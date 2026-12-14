package org.mifos.cashflow.api;

import com.jayway.jsonpath.JsonPath;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

/** Shared helpers for the MockMvc based characterization tests (no assertions of its own). */
abstract class ApiTestBase {

    static final String E = "CashFlowForm.monthlyCashFlows.expense";
    static final String R = "CashFlowForm.monthlyCashFlows.revenue";
    static final String N = "CashFlowForm.monthlyCashFlows.notes";
    static final String CUM = "cashFlowForm.cumulativeCashFlow.should.be.greater.than.zero";
    static final String CAP0 = "cashFlowForm.totalCapital.should.be.greater.than.zero";
    static final String LIABN = "cashFlowForm.totalLiability.should.be.non.negative";
    static final String CAPE = "cashFlowForm.totalCapital.should.not.be.empty";
    static final String LIABE = "cashFlowForm.totalLiability.should.not.be.empty";
    static final String RATIO = "cashFlowForm.indebtednessRatio.more.than.allowed";
    static final String MAXM = "cashFlowForm.numberOfMonths.should.not.exceed.maximum";

    @Autowired
    protected MockMvc mvc;

    /** Test bodies are written with single quotes for readability. */
    static String j(String s) {
        return s.replace('\'', '"');
    }

    static String m(String date, Object revenue, Object expense) {
        return "{'monthDate':'" + date + "','revenue':" + revenue + ",'expense':" + expense + "}";
    }

    static String mn(String date, Object revenue, Object expense, String notes) {
        return "{'monthDate':'" + date + "','revenue':" + revenue + ",'expense':" + expense
                + ",'notes':" + (notes == null ? "null" : "'" + notes + "'") + "}";
    }

    static String det(Object capital, Object liability, String... months) {
        return "{'totalCapital':" + capital + ",'totalLiability':" + liability
                + ",'monthlyCashFlows':[" + String.join(",", months) + "]}";
    }

    /** body for validate; capture/loan/ratio/detail may be null (then the field is omitted). */
    static String val(Object capture, Object loan, Object ratio, String detail) {
        List<String> parts = new ArrayList<>();
        if (capture != null) {
            parts.add("'captureCapitalLiabilityInfo':" + capture);
        }
        if (loan != null) {
            parts.add("'loanAmount':" + loan);
        }
        if (ratio != null) {
            parts.add("'indebtednessRatio':" + ratio);
        }
        if (detail != null) {
            parts.add("'cashFlowDetail':" + detail);
        }
        return "{" + String.join(",", parts) + "}";
    }

    /** Shared example of TC-CF-056..061: 5月 r100/e10, 6月 r50/e0, 7月 r0/e0, capital 123, liability 456. */
    static String sharedDetail() {
        return det(123, 456, m("2012-05-01", 100, 10), m("2012-06-01", 50, 0), m("2012-07-01", 0, 0));
    }

    static String details(String disbursement, Object loan, String detail) {
        return "{'disbursementDate':'" + disbursement + "','loanAmount':" + loan + ",'cashFlowDetail':" + detail + "}";
    }

    ResultActions post(String url, String body) throws Exception {
        return mvc.perform(MockMvcRequestBuilders.post(url).contentType(MediaType.APPLICATION_JSON).content(j(body)));
    }

    ResultActions get(String url) throws Exception {
        return mvc.perform(MockMvcRequestBuilders.get(url));
    }

    static String body(ResultActions r) throws Exception {
        return r.andReturn().getResponse().getContentAsString();
    }

    static List<String> codes(ResultActions r) throws Exception {
        return JsonPath.read(body(r), "$.errors[*].code");
    }

    static List<String> messages(ResultActions r) throws Exception {
        return JsonPath.read(body(r), "$.errors[*].message");
    }

    /** args[0] of every error, in order. */
    static List<Object> firstArgs(ResultActions r) throws Exception {
        return JsonPath.read(body(r), "$.errors[*].args[0]");
    }

    static List<Object> secondArgs(ResultActions r) throws Exception {
        return JsonPath.read(body(r), "$.errors[*].args[1]");
    }

    /** Raw JSON number texts of every occurrence of "field": (keeps scale, e.g. 1050.0). */
    static List<String> nums(String json, String field) {
        Matcher mt = Pattern.compile("\"" + field + "\":(-?[0-9.]+)").matcher(json);
        List<String> out = new ArrayList<>();
        while (mt.find()) {
            out.add(mt.group(1));
        }
        return out;
    }

    static double num(String json, String path) {
        return ((Number) JsonPath.read(json, path)).doubleValue();
    }
}
