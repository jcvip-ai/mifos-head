package org.mifos.cashflow.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Locale;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.MessageSource;

@SpringBootTest
class CashflowMessagesTest {

    @Autowired
    private MessageSource messageSource;

    @Test
    @DisplayName("TC-CF-053 九個錯誤代碼皆可解析；大小寫互換的版本查無")
    void codesResolve() {
        List<String> codes = List.of(
                "CashFlowForm.monthlyCashFlows.expense",
                "CashFlowForm.monthlyCashFlows.revenue",
                "CashFlowForm.monthlyCashFlows.notes",
                "cashFlowForm.cumulativeCashFlow.should.be.greater.than.zero",
                "cashFlowForm.totalCapital.should.not.be.empty",
                "cashFlowForm.totalCapital.should.be.greater.than.zero",
                "cashFlowForm.totalLiability.should.not.be.empty",
                "cashFlowForm.totalLiability.should.be.non.negative",
                "cashFlowForm.indebtednessRatio.more.than.allowed");
        for (String code : codes) {
            assertThat(messageSource.getMessage(code, null, null, Locale.ENGLISH)).as(code).isNotBlank();
            char first = code.charAt(0);
            char swapped = Character.isUpperCase(first) ? Character.toLowerCase(first) : Character.toUpperCase(first);
            String other = swapped + code.substring(1);
            assertThat(messageSource.getMessage(other, null, null, Locale.ENGLISH)).as(other).isNull();
        }
    }
}
