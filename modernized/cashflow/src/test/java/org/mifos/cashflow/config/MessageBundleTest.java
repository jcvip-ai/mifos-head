package org.mifos.cashflow.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.InputStream;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.MessageSource;

@SpringBootTest
class MessageBundleTest {

    private static final List<String> CODES = List.of(
            "CashFlowForm.monthlyCashFlows.expense",
            "CashFlowForm.monthlyCashFlows.revenue",
            "CashFlowForm.monthlyCashFlows.notes",
            "cashFlowForm.cumulativeCashFlow.should.be.greater.than.zero",
            "cashFlowForm.totalCapital.should.not.be.empty",
            "cashFlowForm.totalCapital.should.be.greater.than.zero",
            "cashFlowForm.totalLiability.should.not.be.empty",
            "cashFlowForm.totalLiability.should.be.non.negative",
            "cashFlowForm.indebtednessRatio.more.than.allowed");

    @Autowired
    private MessageSource messageSource;

    @Test
    @DisplayName("TC-CF-065 message keys copied verbatim and resolvable in default locale")
    void keysCopied() throws Exception {
        Properties props = new Properties();
        try (InputStream in = getClass().getResourceAsStream("/cashflow_messages.properties")) {
            assertThat(in).isNotNull();
            props.load(in);
        }
        assertThat(props.stringPropertyNames()).containsAll(CODES);
        for (String code : CODES) {
            String msg = messageSource.getMessage(code, new Object[] {"May", "2012"}, Locale.ENGLISH);
            assertThat(msg).isNotBlank().isNotEqualTo(code);
        }
    }
}
