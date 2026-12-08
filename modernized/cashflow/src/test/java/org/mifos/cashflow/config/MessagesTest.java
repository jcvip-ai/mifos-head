package org.mifos.cashflow.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class MessagesTest {

    @Test
    @DisplayName("TC-CF-053 預設訊息檔第 10～18 行與舊檔逐行相同")
    void tc053() throws Exception {
        List<String> expected = List.of(
                "CashFlowForm.monthlyCashFlows.expense=Please specify expense for {0} {1}.",
                "CashFlowForm.monthlyCashFlows.revenue=Please specify revenue for {0} {1}.",
                "CashFlowForm.monthlyCashFlows.notes=Notes should be less than 300 characters for {0} {1}.",
                "cashFlowForm.cumulativeCashFlow.should.be.greater.than.zero=Cumulative cash flow for {0} {1} should be greater than zero.",
                "cashFlowForm.totalCapital.should.be.greater.than.zero=Total Capital needs to be a value greater than zero.",
                "cashFlowForm.totalLiability.should.be.non.negative=Total Liability needs to be non negative.",
                "cashFlowForm.totalCapital.should.not.be.empty=Please specify the total capital.",
                "cashFlowForm.totalLiability.should.not.be.empty=Please specify the total liability.",
                "cashFlowForm.indebtednessRatio.more.than.allowed=Indebtedness rate of the client is {0} % which is greater than allowed value of {1} %.");
        try (InputStream in = getClass().getResourceAsStream("/cashflow_messages.properties")) {
            assertThat(in).isNotNull();
            List<String> lines = new String(in.readAllBytes(), StandardCharsets.UTF_8).lines().toList();
            assertThat(lines.subList(9, 18)).isEqualTo(expected);
        }
    }
}
