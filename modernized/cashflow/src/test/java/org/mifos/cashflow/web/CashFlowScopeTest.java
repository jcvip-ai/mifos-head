package org.mifos.cashflow.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.jayway.jsonpath.JsonPath;
import java.util.Set;
import java.util.TreeSet;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

@SpringBootTest
@AutoConfigureMockMvc
class CashFlowScopeTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    @Qualifier("requestMappingHandlerMapping")
    private RequestMappingHandlerMapping mappings;

    private MvcResult validate(String json, String acceptLanguage) throws Exception {
        var builder = post("/api/cashflow/validate").contentType(MediaType.APPLICATION_JSON).content(json);
        if (acceptLanguage != null) {
            builder.header("Accept-Language", acceptLanguage);
        }
        return mvc.perform(builder).andReturn();
    }

    @Test
    @DisplayName("TC-CF-043 找不到 captureCashFlow.xml 與 Web Flow 設定；映射的端點只有六類（含 GET 共 7 個）")
    void noWebFlowOnlySixEndpoints() {
        assertThat(new ClassPathResource("org/mifos/platform/cashflow/ui/flows/captureCashFlow.xml").exists()).isFalse();
        assertThat(new ClassPathResource("captureCashFlow.xml").exists()).isFalse();
        assertThat(new ClassPathResource("META-INF/spring/CashFlowContext.xml").exists()).isFalse();

        Set<String> actual = new TreeSet<>();
        mappings.getHandlerMethods().forEach((info, method) -> {
            if (method.getBeanType().getName().startsWith("org.mifos.cashflow")) {
                actual.add(describe(info));
            }
        });
        assertThat(actual).containsExactlyInAnyOrder(
                "GET /api/cashflow/{id:\\d+}",
                "POST /api/cashflow",
                "POST /api/cashflow/boundaries",
                "POST /api/cashflow/forms",
                "POST /api/cashflow/loan-account",
                "POST /api/cashflow/loan-details",
                "POST /api/cashflow/validate");
    }

    private static String describe(RequestMappingInfo info) {
        return info.getMethodsCondition().getMethods().iterator().next() + " "
                + info.getPathPatternsCondition().getPatterns().iterator().next().getPatternString();
    }

    @Test
    @DisplayName("TC-CF-044 不產生任何格式或長度錯誤，errors 為空；classpath 沒有 captureCashFlow.ftl 與 captureCashFlow.js")
    void noFrontendLimits() throws Exception {
        String body = "{\"captureCapitalLiabilityInfo\":false,\"monthlyCashFlows\":["
                + "{\"dateTime\":\"2012-05-01T01:01:01.001\",\"revenue\":1234567890123456789012345678901,\"expenses\":0},"
                + "{\"dateTime\":\"2012-06-01T01:01:01.001\",\"revenue\":1.2345,\"expenses\":0}]}";
        MvcResult result = validate(body, null);
        assertThat(result.getResponse().getStatus()).isEqualTo(200);
        assertThat((java.util.List<?>) JsonPath.read(result.getResponse().getContentAsString(), "$.errors")).isEmpty();
        assertThat(getClass().getClassLoader().getResource("captureCashFlow.ftl")).isNull();
        assertThat(getClass().getClassLoader().getResource("captureCashFlow.js")).isNull();
        assertThat(new ClassPathResource("org/mifos/platform/cashflow/ui/views/captureCashFlow.ftl").exists()).isFalse();
        assertThat(new ClassPathResource("META-INF/resources/pages/cashflow/js/captureCashFlow.js").exists()).isFalse();
    }

    @Test
    @DisplayName("TC-CF-045 message 與預設語系（英文）相同；沒有其他語系檔；沒有 calculateRevenueMinusExpenses 端點")
    void onlyDefaultLocale() throws Exception {
        String body = "{\"captureCapitalLiabilityInfo\":false,\"monthlyCashFlows\":["
                + "{\"dateTime\":\"2012-05-01T01:01:01.001\",\"revenue\":100,\"expenses\":null}]}";
        String arabic = JsonPath.read(validate(body, "ar").getResponse().getContentAsString(), "$.errors[0].message");
        String plain = JsonPath.read(validate(body, null).getResponse().getContentAsString(), "$.errors[0].message");
        assertThat(arabic).isEqualTo(plain).isEqualTo("Please specify expense for May 2012.");
        assertThat(new ClassPathResource(
                "org/mifos/platform/cashflow/ui/localizedProperties/cashflow_messages_br.properties").exists()).isFalse();
        assertThat(new ClassPathResource(
                "org/mifos/platform/cashflow/ui/localizedProperties/cashflow_messages.properties").exists()).isTrue();
        mappings.getHandlerMethods().forEach((info, method) ->
                assertThat(method.getMethod().getName()).isNotEqualToIgnoringCase("calculateRevenueMinusExpenses"));
        assertThat(mappings.getHandlerMethods().keySet().stream().map(Object::toString)
                .noneMatch(s -> s.toLowerCase().contains("revenueminusexpenses"))).isTrue();
    }
}
