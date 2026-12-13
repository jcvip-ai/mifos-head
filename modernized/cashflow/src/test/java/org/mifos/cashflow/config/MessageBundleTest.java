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
    private static final List<String> KEYS = List.of(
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
    MessageSource messageSource;

    @Test
    @DisplayName("TC-CF-065 訊息檔 9 個 code 逐字存在（含大小寫），預設語系可解析")
    void keysCopied() throws Exception {
        Properties props = new Properties();
        try (InputStream in = getClass().getClassLoader().getResourceAsStream("cashflow_messages.properties")) {
            assertThat(in).isNotNull();
            props.load(in);
        }
        for (String key : KEYS) {
            assertThat(props.containsKey(key)).as(key).isTrue();
            String resolved = messageSource.getMessage(key, new Object[] {"May", "2012"}, Locale.ENGLISH);
            assertThat(resolved).as(key).isNotBlank().isNotEqualTo(key);
        }
        assertThat(messageSource.getMessage(KEYS.get(8), new Object[] {"1005.0", "1000.0"}, Locale.ENGLISH))
                .isEqualTo("Indebtedness rate of the client is 1005.0 % which is greater than allowed value of 1000.0 %.");
    }
}
